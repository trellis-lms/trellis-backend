package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class VideoTranslationWordsTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String TARGET = "vi";
  private static final String READY = "READY";
  private static final String FAILED = "FAILED";
  private static final String PENDING = "PENDING";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JdbcClient jdbc;
  private final MutableClock clock;

  @BeforeEach
  void freezeTime() {
    clock.freeze();
  }

  @Test
  void theWorkersWordsAreServedTrimmedAndOncePerLine() throws Exception {
    // Given
    val id = requestedTranslation();

    // When
    body(
        record(
            id,
            ready(
                word(" Harbour ", " bến cảng ", 0),
                word("harbour", "cảng", 0),
                word("harbour", "cảng", 1))),
        HttpStatus.OK);
    val words = body(translation(id), HttpStatus.OK).path("words");

    // Then
    assertEquals(2, words.size());
    assertEquals("Harbour", words.get(0).path("word").asString());
    assertEquals("bến cảng", words.get(0).path("meaning").asString());
    assertEquals(0, words.get(0).path("lineIndex").asInt());
    assertEquals(1, words.get(1).path("lineIndex").asInt());
  }

  @Test
  void anAnswerWithUnusableWordsIsRefusedAndStoresNothing() throws Exception {
    // Given
    val id = requestedTranslation();
    val good = word("tide", "thủy triều", 0);
    val refused = new ArrayList<Map<String, Object>>();
    refused.add(ready(word("tide", "thủy triều", 2)));
    refused.add(ready(word("tide", "thủy triều", -1)));
    refused.add(ready(word("  ", "thủy triều", 0)));
    refused.add(ready(word("a".repeat(61), "thủy triều", 0)));
    refused.add(ready(word("tide", " ", 0)));
    refused.add(ready(word("tide", "a".repeat(201), 0)));
    refused.add(ready(word("tide\u0000", "thủy triều", 0)));
    refused.add(ready(Collections.nCopies(2_001, good).toArray()));
    refused.add(Map.of("outcome", FAILED, "failureCode", "UPSTREAM_ERROR", "words", List.of(good)));

    for (int index = 0; index < refused.size(); index++) {
      // When
      val response = record(id, refused.get(index));

      // Then
      assertEquals(
          HttpStatus.BAD_REQUEST.value(), response.statusCode(), index + ": " + response.body());
    }
    body(translation(id), HttpStatus.NOT_FOUND);
    body(record(id, ready(good)), HttpStatus.OK);
  }

  @Test
  void theServersAnswerReplacesABrowsersTranslationAskedOver() throws Exception {
    // Given
    val id = readyTranscript();
    body(saveFromBrowser(id), HttpStatus.OK);
    clock.advance(Duration.ofMinutes(1));
    body(poll(id), HttpStatus.NOT_FOUND);

    // When
    val asked = body(ask(id), HttpStatus.ACCEPTED);
    val polled = body(poll(id), HttpStatus.OK);
    body(record(id, ready(word("tide", "thủy triều", 1))), HttpStatus.OK);
    val stored = body(translation(id), HttpStatus.OK);

    // Then
    assertEquals(PENDING, asked.path("status").asString());
    assertEquals(PENDING, polled.path("status").asString());
    assertEquals(READY, body(poll(id), HttpStatus.OK).path("status").asString());
    assertEquals("SERVER_MACHINE", stored.path("engine").asString());
    assertEquals("bến cảng", stored.path("segments").get(0).path("text").asString());
    assertEquals("tide", stored.path("words").get(0).path("word").asString());
    assertEquals(clock.instant().toString(), stored.path("createdAt").asString());
  }

  @Test
  void aBrowserUploadDoesNotEndTheWaitForTheWorker() throws Exception {
    // Given
    val id = requestedTranslation();
    clock.advance(Duration.ofMinutes(1));
    body(saveFromBrowser(id), HttpStatus.OK);

    // When
    val polled = body(poll(id), HttpStatus.OK);
    val asked = body(ask(id), HttpStatus.ACCEPTED);
    body(record(id, ready(word("tide", "thủy triều", 1))), HttpStatus.OK);

    // Then
    assertEquals(PENDING, polled.path("status").asString());
    assertEquals(PENDING, asked.path("status").asString());
    assertEquals(READY, body(poll(id), HttpStatus.OK).path("status").asString());
    assertEquals(1, body(translation(id), HttpStatus.OK).path("words").size());
  }

  @Test
  void aFailedAnswerKeepsTheBrowsersTranslationAndStaysFailed() throws Exception {
    // Given
    val id = requestedTranslation();
    val saved = body(saveFromBrowser(id), HttpStatus.OK);

    // When
    body(
        record(id, Map.of("outcome", FAILED, "failureCode", "UPSTREAM_ERROR", "attempt", 1)),
        HttpStatus.OK);

    // Then
    assertEquals(FAILED, body(poll(id), HttpStatus.OK).path("status").asString());
    assertEquals(saved, body(translation(id), HttpStatus.OK));
  }

  @Test
  void aServersTranslationIsNeverAskedForOrReplacedAgain() throws Exception {
    // Given
    val id = requestedTranslation();
    body(record(id, ready(word("tide", "thủy triều", 1))), HttpStatus.OK);
    val before = body(translation(id), HttpStatus.OK);
    clock.advance(Duration.ofHours(1));

    // When
    val asked = body(ask(id), HttpStatus.OK);
    val uploaded = body(saveFromBrowser(id), HttpStatus.OK);
    body(record(id, ready(word("harbour", "bến cảng", 0))), HttpStatus.OK);

    // Then
    assertEquals(READY, asked.path("status").asString());
    assertEquals(before, uploaded);
    assertEquals(before, body(translation(id), HttpStatus.OK));
    assertEquals(1, events(id));
  }

  private String requestedTranslation() throws Exception {
    val id = readyTranscript();
    body(ask(id), HttpStatus.ACCEPTED);
    return id;
  }

  private String readyTranscript() throws Exception {
    val videoId = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    val id =
        body(
                send("POST", TRANSCRIPTS, learner(), Map.of("videoId", videoId, "language", "en")),
                HttpStatus.ACCEPTED)
            .path("id")
            .asString();
    body(
        send(
            "PUT",
            TRANSCRIPTS + "/" + id + "/result",
            worker(),
            Map.of(
                "outcome",
                READY,
                "track",
                Map.of("kind", "MANUAL", "sourceLanguage", "en"),
                "segments",
                segments("the harbour", "the tide"),
                "attempt",
                1)),
        HttpStatus.OK);
    return id;
  }

  private HttpResponse<String> ask(final String id) throws Exception {
    return send(
        "POST",
        TRANSCRIPTS + "/" + id + "/translation-requests",
        learner(),
        Map.of("targetLanguage", TARGET));
  }

  private HttpResponse<String> poll(final String id) throws Exception {
    return send("GET", TRANSCRIPTS + "/" + id + "/translation-requests/" + TARGET, learner(), null);
  }

  private HttpResponse<String> saveFromBrowser(final String id) throws Exception {
    return send(
        "PUT",
        TRANSCRIPTS + "/" + id + "/translations/" + TARGET,
        learner(),
        Map.of("engine", "BROWSER_ON_DEVICE", "segments", segments("một", "hai")));
  }

  private int events(final String transcriptId) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event"
                + " WHERE event_type = 'video.transcript.translation.requested'"
                + " AND payload->>'transcriptId' = :id")
        .param("id", transcriptId)
        .query(Integer.class)
        .single();
  }

  private static List<Map<String, Object>> segments(final String first, final String second) {
    return List.of(
        Map.of("startMs", 0, "endMs", 900, "text", first),
        Map.of("startMs", 1_000, "endMs", 1_900, "text", second));
  }

  private static Map<String, Object> ready(final Object... words) {
    return Map.of(
        "outcome", READY, "segments", segments("bến cảng", "thủy triều"), "words", List.of(words));
  }

  private static Map<String, Object> word(
      final String word, final String meaning, final int lineIndex) {
    return Map.of("word", word, "meaning", meaning, "lineIndex", lineIndex);
  }

  private HttpResponse<String> record(final String id, final Object result) throws Exception {
    return send(
        "PUT",
        TRANSCRIPTS + "/" + id + "/translation-requests/" + TARGET + "/result",
        worker(),
        result);
  }

  private HttpResponse<String> translation(final String id) throws Exception {
    return send("GET", TRANSCRIPTS + "/" + id + "/translations/" + TARGET, learner(), null);
  }

  private HttpResponse<String> send(
      final String method, final String path, final String token, final Object body)
      throws Exception {
    return http.request(port, method, path, token, body);
  }

  private JsonNode body(final HttpResponse<String> response, final HttpStatus expected) {
    return http.assertJsonBody(response, expected.value());
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }
}
