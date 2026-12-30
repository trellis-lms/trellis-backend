package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.video.support.ReadingEngineVersion;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class VideoReadingsTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String READY = "READY";
  private static final String FAILED = "FAILED";
  private static final String PENDING = "PENDING";
  private static final Duration PAST_RETRY_DELAY = Duration.ofMinutes(16);

  @LocalServerPort private int port;

  private final TestApiClient http;
  // Proving a refused result changed nothing means comparing the raw row.
  private final JdbcClient jdbc;
  private final MutableClock clock;
  private final ReadingEngineVersion engineVersion;

  @BeforeEach
  void freezeTime() {
    clock.freeze();
  }

  @AfterEach
  void restoreEngineVersion() {
    currentEngine(1);
  }

  @Test
  void learnersAskingTogetherShareOneRowAndOneEventWithoutCaptionText() throws Exception {
    // Given
    val id = readyTranscript("ja", "ja", "今日は行った");
    val pool = Executors.newFixedThreadPool(2);
    final Callable<HttpResponse<String>> ask = () -> ask(learner(), id);

    // When
    val answers = pool.invokeAll(List.of(ask, ask));
    pool.shutdown();

    // Then
    for (val answer : answers) {
      assertEquals(PENDING, body(answer.get(), HttpStatus.ACCEPTED).path("status").asString());
    }
    assertEquals(1, rows(id));
    val events = events(id);
    assertEquals(1, events.size());
    assertTrue(events.getFirst().contains("\"language\": \"ja\""), events.getFirst());
    assertTrue(events.getFirst().contains("\"transcriptId\": \"" + id + "\""), events.getFirst());
    assertFalse(events.getFirst().contains("今日"), events.getFirst());
  }

  @Test
  void theWorkerReadsTheCaptionsAndLaterLearnersGetTheStoredReadings() throws Exception {
    // Given: emoji, full-width digits, mixed Latin, a line break and spaces at the edges.
    val first = "今日は😀１２３";
    val second = " Java と\nKotlin ";
    val id = readyTranscript("ja", "ja", first, second);
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    val worker = worker();

    // When
    val captions = body(send("GET", TRANSCRIPTS + "/" + id, worker, null), HttpStatus.OK);
    val recorded =
        body(
            put(
                worker,
                id,
                ready(
                    1,
                    line(kana("今日", "きょう"), plain("は"), plain("😀"), kana("１２３", "ひゃくにじゅうさん")),
                    line(plain(" Java "), plain("と\n"), plain("Kotlin ")))),
            HttpStatus.OK);
    val later = body(ask(learner(), id), HttpStatus.OK);

    // Then
    assertEquals(first, captions.path("segments").get(0).path("text").asString());
    assertEquals(READY, recorded.path("status").asString());
    assertEquals(recorded, later);
    assertEquals(second, joined(later, 1));
    val piece = later.path("lines").get(0).path("pieces").get(0);
    assertEquals("きょう", piece.path("readings").path("kana").asString());
    assertFalse(piece.path("readings").has("pinyin"));
    assertFalse(piece.path("uncertain").asBoolean());
    assertFalse(later.path("lines").get(0).path("pieces").get(1).has("readings"));
    assertEquals(1, later.path("engineVersion").asInt());
    assertEquals(1, events(id).size());
  }

  @Test
  void aChineseResultCarriesPinyinAndZhuyinTogether() throws Exception {
    // Given
    val id = readyTranscript("zh", "zh-Hans", "银行");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    val piece =
        Map.of(
            "text",
            "银行",
            "readings",
            Map.of("pinyin", "yínháng", "zhuyin", "ㄧㄣˊ ㄏㄤˊ"),
            "uncertain",
            true);

    // When
    val kanaOnly = put(worker(), id, ready(1, line(kana("银行", "ぎんこう"))));
    val pinyinOnly =
        put(
            worker(),
            id,
            ready(1, line(Map.of("text", "银行", "readings", Map.of("pinyin", "yínháng")))));
    val recorded = body(put(worker(), id, ready(1, line(piece))), HttpStatus.OK);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), kanaOnly.statusCode(), kanaOnly.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), pinyinOnly.statusCode(), pinyinOnly.body());
    val stored = recorded.path("lines").get(0).path("pieces").get(0);
    assertEquals("yínháng", stored.path("readings").path("pinyin").asString());
    assertEquals("ㄧㄣˊ ㄏㄤˊ", stored.path("readings").path("zhuyin").asString());
    assertTrue(stored.path("uncertain").asBoolean());
  }

  @Test
  void aResultThatDoesNotFitIsRefusedAndChangesNothing() throws Exception {
    // Given
    val text = "が 行😀 ";
    val id = readyTranscript("ja", "ja", text, "はい");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    val worker = worker();
    val good = line(plain("はい"));
    val refused = new ArrayList<Map<String, Object>>();
    refused.add(ready(1, line(plain(text))));
    refused.add(ready(1, line(plain(text)), good, good));
    refused.add(ready(1, line(plain(text.strip())), good));
    refused.add(ready(1, line(plain(Normalizer.normalize(text, Normalizer.Form.NFD))), good));
    refused.add(ready(1, good, line(plain(text))));
    refused.add(ready(1, line(plain(text), plain("")), good));
    refused.add(ready(1, line(plain("が 行\ud83d"), plain("\ude00 ")), good));
    refused.add(ready(1, line(plain(text)), line()));
    refused.add(ready(1, line(kana(text, "  ")), good));
    refused.add(ready(1, line(kana(text, "あ".repeat(201))), good));
    refused.add(ready(1, line(kana(text, "あ\u0000")), good));
    refused.add(ready(1, line(Map.of("text", text, "readings", Map.of())), good));
    refused.add(
        ready(
            1, line(Map.of("text", text, "readings", Map.of("pinyin", "a", "zhuyin", "ㄚ"))), good));
    refused.add(ready(1, line(Map.of("text", text, "uncertain", true)), good));
    refused.add(ready(0, line(plain(text)), good));
    refused.add(Map.of("outcome", READY, "lines", List.of(line(plain(text)), good)));
    refused.add(Map.of("outcome", FAILED));
    refused.add(Map.of("outcome", FAILED, "failureCode", "ENGINE_ERROR", "lines", List.of(good)));
    val before = row(id);

    for (int index = 0; index < refused.size(); index++) {
      // When
      val response = put(worker, id, refused.get(index));

      // Then
      assertEquals(
          HttpStatus.BAD_REQUEST.value(), response.statusCode(), index + ": " + response.body());
      assertEquals(before, row(id), "case " + index);
    }
  }

  @Test
  void aRepeatedOrLateAnswerDoesNotReplaceAGoodOne() throws Exception {
    // Given
    val id = readyTranscript("ja", "ja", "行く");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    body(put(worker(), id, ready(1, line(kana("行く", "いく")))), HttpStatus.OK);
    val before = row(id);

    // When
    val repeated = body(put(worker(), id, ready(1, line(kana("行く", "ゆく")))), HttpStatus.OK);
    val lateFailure = body(put(worker(), id, failed("ENGINE_ERROR")), HttpStatus.OK);

    // Then
    assertEquals("いく", reading(repeated));
    assertEquals(READY, lateFailure.path("status").asString());
    assertEquals(before, row(id));
  }

  @Test
  void aFailureIsAskedAgainOnlyAfterTheRetryDelay() throws Exception {
    // Given
    val id = readyTranscript("zh", "zh", "銀行");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    body(put(worker(), id, failed("ENGINE_ERROR")), HttpStatus.OK);

    // When
    val early = body(ask(learner(), id), HttpStatus.OK);
    clock.advance(PAST_RETRY_DELAY);
    val retried = body(ask(learner(), id), HttpStatus.ACCEPTED);
    val whilePending = body(ask(learner(), id), HttpStatus.ACCEPTED);

    // Then
    assertEquals(FAILED, early.path("status").asString());
    assertEquals("ENGINE_ERROR", early.path("failureCode").asString());
    assertTrue(early.path("lines").isEmpty());
    assertEquals(PENDING, retried.path("status").asString());
    assertTrue(whilePending.path("lines").isEmpty());
    assertEquals(2, events(id).size());
  }

  @Test
  void anUnsupportedScriptIsAskedAgainOnlyByANewerEngine() throws Exception {
    // Given
    val id = readyTranscript("zh", "zh", "銀行");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    body(put(worker(), id, failed("UNSUPPORTED_SCRIPT")), HttpStatus.OK);
    clock.advance(PAST_RETRY_DELAY);

    // When
    val later = body(ask(learner(), id), HttpStatus.OK);
    val eventsBeforeUpgrade = events(id).size();
    currentEngine(2);
    val upgraded = body(ask(learner(), id), HttpStatus.ACCEPTED);

    // Then
    assertEquals(FAILED, later.path("status").asString());
    assertEquals("UNSUPPORTED_SCRIPT", later.path("failureCode").asString());
    assertEquals(1, eventsBeforeUpgrade);
    assertEquals(PENDING, upgraded.path("status").asString());
    assertEquals(2, events(id).size());
  }

  @Test
  void aRequestWithoutAnAnswerIsSentAgainAfterThePendingTimeout() throws Exception {
    // Given
    val id = readyTranscript("ja", "ja", "行く");
    body(ask(learner(), id), HttpStatus.ACCEPTED);

    // When
    clock.advance(Duration.ofMinutes(31));
    body(ask(learner(), id), HttpStatus.ACCEPTED);

    // Then
    assertEquals(2, events(id).size());
    assertEquals(1, rows(id));
  }

  @Test
  void readingsOfAnOlderEngineAreServedWhileTheyAreRecomputed() throws Exception {
    // Given
    val id = readyTranscript("ja", "ja", "行く");
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    body(put(worker(), id, ready(1, line(kana("行く", "いく")))), HttpStatus.OK);
    currentEngine(2);

    // When: the next ask queues the recompute, and it fails.
    val asked = body(ask(learner(), id), HttpStatus.ACCEPTED);
    val polled = read(id);
    body(put(worker(), id, failed("ENGINE_ERROR")), HttpStatus.OK);
    val afterFailure = body(ask(learner(), id), HttpStatus.OK);

    // Then: the old readings stay.
    assertEquals(PENDING, asked.path("status").asString());
    assertEquals("いく", reading(asked));
    assertEquals("いく", reading(polled));
    assertEquals(FAILED, afterFailure.path("status").asString());
    assertEquals("いく", reading(afterFailure));
    assertEquals(1, afterFailure.path("engineVersion").asInt());

    // When: a worker that still runs the old engine answers the retry.
    clock.advance(PAST_RETRY_DELAY);
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    body(put(worker(), id, ready(1, line(kana("行く", "いく")))), HttpStatus.OK);
    val lagging = body(ask(learner(), id), HttpStatus.OK);
    clock.advance(PAST_RETRY_DELAY);
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    val recomputed = body(put(worker(), id, ready(2, line(kana("行く", "ゆく")))), HttpStatus.OK);
    val current = body(ask(learner(), id), HttpStatus.OK);

    // Then: it is not asked on every opening, and the new engine's lines replace the old ones.
    assertEquals(READY, lagging.path("status").asString());
    assertEquals("ゆく", reading(recomputed));
    assertEquals(2, current.path("engineVersion").asInt());
    assertEquals(4, events(id).size());

    // When: a stale engine answers a later request.
    currentEngine(3);
    body(ask(learner(), id), HttpStatus.ACCEPTED);
    val stale = body(put(worker(), id, ready(1, line(kana("行く", "いく")))), HttpStatus.OK);

    // Then
    assertEquals(PENDING, stale.path("status").asString());
    assertEquals("ゆく", reading(stale));
  }

  @Test
  void onlyJapaneseAndSimplifiedChineseCaptionsCanBeAsked() throws Exception {
    for (val language : List.of("zh-TW", "zh-Hant", "zh-HK", "yue", "en", "ja-Latn")) {
      // Given
      val id = readyTranscript("zh", language, "text");

      // When
      val problem = body(ask(learner(), id), HttpStatus.UNPROCESSABLE_CONTENT);

      // Then
      assertEquals(
          "VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED",
          problem.path("code").asString(),
          language);
      assertEquals(0, rows(id));
      assertTrue(events(id).isEmpty());
    }
    for (val language : List.of("ja-JP", "zh", "zh-CN", "zh-Hans", "zh-SG")) {
      body(ask(learner(), readyTranscript("zh", language, "text")), HttpStatus.ACCEPTED);
    }
  }

  @Test
  void theRoutesAreRefusedToCallersWithoutTheirPermission() throws Exception {
    // Given
    val id = readyTranscript("ja", "ja", "行く");
    val result = ready(1, line(plain("行く")));
    body(ask(learner(), id), HttpStatus.ACCEPTED);

    // When & Then
    body(put(learner(), id, result), HttpStatus.FORBIDDEN);
    body(ask(worker(), id), HttpStatus.FORBIDDEN);
    body(send("GET", path(id), worker(), null), HttpStatus.FORBIDDEN);
    assertEquals(HttpStatus.UNAUTHORIZED.value(), send("POST", path(id), null, null).statusCode());
    assertEquals(PENDING, read(id).path("status").asString());
  }

  @Test
  void unknownAndUnaskedAndUnfinishedTranscriptsAreTold() throws Exception {
    // Given
    val unasked = readyTranscript("ja", "ja", "行く");
    val pending = requestTranscript("ja");

    // When
    val unknown = body(ask(learner(), "999999999"), HttpStatus.NOT_FOUND);
    val none = body(send("GET", path(unasked), learner(), null), HttpStatus.NOT_FOUND);
    val noRequest = body(put(worker(), unasked, ready(1, line(plain("行く")))), HttpStatus.NOT_FOUND);
    val notReady = body(ask(learner(), pending), HttpStatus.CONFLICT);

    // Then
    assertEquals("VIDEO_TRANSCRIPT_NOT_FOUND", unknown.path("code").asString());
    assertEquals("VIDEO_TRANSCRIPT_READINGS_NOT_FOUND", none.path("code").asString());
    assertEquals("VIDEO_TRANSCRIPT_READINGS_NOT_FOUND", noRequest.path("code").asString());
    assertEquals("VIDEO_TRANSCRIPT_NOT_READY", notReady.path("code").asString());
  }

  private String requestTranscript(final String language) throws Exception {
    val videoId = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    return body(
            send("POST", TRANSCRIPTS, learner(), Map.of("videoId", videoId, "language", language)),
            HttpStatus.ACCEPTED)
        .path("id")
        .asString();
  }

  private String readyTranscript(
      final String requested, final String captions, final String... lines) throws Exception {
    val id = requestTranscript(requested);
    val segments = new ArrayList<Map<String, Object>>();
    for (int index = 0; index < lines.length; index++) {
      segments.add(
          Map.of("startMs", index * 1_000, "endMs", index * 1_000 + 900, "text", lines[index]));
    }
    val recorded =
        body(
            send(
                "PUT",
                TRANSCRIPTS + "/" + id + "/result",
                worker(),
                Map.of(
                    "outcome",
                    READY,
                    "track",
                    Map.of("kind", "MANUAL", "sourceLanguage", captions),
                    "segments",
                    segments,
                    "attempt",
                    1)),
            HttpStatus.OK);
    // Captions in another language are kept as a transcript of their own.
    return recorded.path("fallbackTranscriptId").asString(id);
  }

  private static Map<String, Object> plain(final String text) {
    return Map.of("text", text);
  }

  private static Map<String, Object> kana(final String text, final String kana) {
    return Map.of("text", text, "readings", Map.of("kana", kana));
  }

  private static Map<String, Object> line(final Object... pieces) {
    return Map.of("pieces", List.of(pieces));
  }

  private static Map<String, Object> ready(final int engine, final Object... lines) {
    return Map.of("outcome", READY, "engineVersion", engine, "lines", List.of(lines));
  }

  private static Map<String, Object> failed(final String code) {
    return Map.of("outcome", FAILED, "failureCode", code, "attempt", 1);
  }

  private static String path(final String id) {
    return TRANSCRIPTS + "/" + id + "/readings";
  }

  private HttpResponse<String> ask(final String token, final String id) throws Exception {
    return send("POST", path(id), token, null);
  }

  private HttpResponse<String> put(final String token, final String id, final Object result)
      throws Exception {
    return send("PUT", path(id) + "/result", token, result);
  }

  private JsonNode read(final String id) throws Exception {
    return body(send("GET", path(id), learner(), null), HttpStatus.OK);
  }

  private HttpResponse<String> send(
      final String method, final String path, final String token, final Object body)
      throws Exception {
    return http.request(port, method, path, token, body);
  }

  private JsonNode body(final HttpResponse<String> response, final HttpStatus expected) {
    return http.assertJsonBody(response, expected.value());
  }

  private static String reading(final JsonNode view) {
    return view.path("lines").get(0).path("pieces").get(0).path("readings").path("kana").asString();
  }

  private static String joined(final JsonNode view, final int line) {
    val text = new StringBuilder();
    view.path("lines")
        .get(line)
        .path("pieces")
        .valueStream()
        .forEach(piece -> text.append(piece.path("text").asString()));
    return text.toString();
  }

  private void currentEngine(final int version) {
    ReflectionTestUtils.setField(engineVersion, "current", version);
  }

  private int rows(final String id) {
    return jdbc.sql("SELECT count(*) FROM video_transcript_reading WHERE transcript_id = :id")
        .param("id", Long.parseLong(id))
        .query(Integer.class)
        .single();
  }

  private Map<String, Object> row(final String id) {
    return jdbc.sql(
            "SELECT status, failure_code, engine_version, lines::text AS lines, completed_at,"
                + " version FROM video_transcript_reading WHERE transcript_id = :id")
        .param("id", Long.parseLong(id))
        .query()
        .singleRow();
  }

  private List<String> events(final String transcriptId) {
    return jdbc.sql(
            "SELECT payload::text FROM outbox_event"
                + " WHERE event_type = 'video.transcript.readings.requested'"
                + " AND payload->>'transcriptId' = :id")
        .param("id", transcriptId)
        .query(String.class)
        .list();
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }
}
