package io.trellis.app.review;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class SentenceCardReadingsTest {
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String SENTENCES = "/api/review/sentences";
  private static final String WORDS = "/api/review/words";
  private static final String CARDS = "/api/review/cards";
  private static final String QUEUE = "/api/review/queue";
  private static final String ANSWERS = "/api/video-practice/answers";
  private static final String BANK = "银行很大。";

  @LocalServerPort private int port;

  private final TestApiClient http;

  @Test
  void aSavedSentenceCarriesTheReadingOfItsLine() throws Exception {
    // Given
    val video = video();
    val transcript = readyTranscript(video, "zh", "zh-Hans", "你好", BANK);
    storeChineseReadings(transcript);
    val learner = learner();

    // When
    val card = save(learner, video, transcript, "zh-Hans", 1_000, BANK);

    // Then
    assertChineseReading(card);
    val id = card.path("id").asString();
    val detail = body("GET", CARDS + "/" + id, learner, null, HttpStatus.OK);
    assertChineseReading(detail.path("card"));
    val listed = body("GET", CARDS, learner, null, HttpStatus.OK).path("items").get(0);
    assertChineseReading(listed);
    val queued = body("GET", QUEUE, learner, null, HttpStatus.OK).path("batch").get(0);
    assertChineseReading(queued);
  }

  @Test
  void aCardMadeFromAMissedAnswerCarriesTheReading() throws Exception {
    // Given
    val video = video();
    val transcript = readyTranscript(video, "ja", "ja", "今日は行った");
    storeReadings(
        transcript,
        line(
            piece("今日", Map.of("kana", "きょう"), false),
            piece("は", null, false),
            piece("行", Map.of("kana", "い"), false),
            piece("った", null, false)));
    val learner = learner();
    val answer = new HashMap<String, Object>();
    answer.put("videoId", video);
    answer.put("transcriptId", transcript);
    answer.put("language", "ja");
    answer.put("kind", "DICTATION");
    answer.put("segmentStartMs", 0);
    answer.put("segmentEndMs", 900);
    answer.put("sentence", "今日は行った");
    answer.put("answers", List.of("typed"));
    answer.put("correctCount", 0);
    answer.put("totalCount", 1);
    answer.put("score", 0);

    // When
    val made = body("POST", ANSWERS, learner, answer, HttpStatus.CREATED);

    // Then
    val id = made.path("sentenceCard").path("cardId").asString();
    val card = body("GET", CARDS + "/" + id, learner, null, HttpStatus.OK).path("card");
    assertEquals("きょうはいった", card.path("pronunciation").get(0).asString());
    assertEquals(4, card.path("sentence").path("readingPieces").size());
  }

  @Test
  void aCardSavedBeforeTheReadingsGetsThemWhenTheyAreStored() throws Exception {
    // Given
    val video = video();
    val transcript = readyTranscript(video, "zh", "zh-Hans", "你好", BANK);
    val learner = learner();
    val early = save(learner, video, transcript, "zh-Hans", 1_000, BANK);
    assertTrue(early.path("pronunciation").isEmpty(), early.toString());
    assertTrue(early.path("sentence").path("readingPieces").isEmpty(), early.toString());

    // When
    storeChineseReadings(transcript);

    // Then
    val card =
        body("GET", CARDS + "/" + early.path("id").asString(), learner, null, HttpStatus.OK)
            .path("card");
    assertChineseReading(card);
    assertEquals(early.path("version").asLong(), card.path("version").asLong());
  }

  @Test
  void aTraditionalChineseSentenceStaysWithoutAReading() throws Exception {
    // Given
    val video = video();
    val transcript = readyTranscript(video, "zh-TW", "zh-TW", "銀行很大。");
    send("POST", TRANSCRIPTS + "/" + transcript + "/readings", learner(), null);

    // When
    val card = save(learner(), video, transcript, "zh-TW", 0, "銀行很大。");

    // Then
    assertTrue(card.path("pronunciation").isEmpty(), card.toString());
    assertTrue(card.path("sentence").path("readingPieces").isEmpty(), card.toString());
  }

  @Test
  void aWordCardKeepsTheReadingItWasSavedWith() throws Exception {
    // Given
    val video = video();
    val transcript = readyTranscript(video, "zh", "zh-Hans", BANK);
    val learner = learner();
    val word =
        Map.of(
            "surface",
            "银行",
            "language",
            "zh-Hans",
            "pronunciation",
            List.of("yín", "háng"),
            "source",
            Map.of(
                "videoId",
                video,
                "transcriptId",
                transcript,
                "startMs",
                0,
                "endMs",
                900,
                "sentence",
                BANK));
    val saved = body("POST", WORDS, learner, word, HttpStatus.CREATED);

    // When
    storeReadings(transcript, line(piece(BANK, Map.of("pinyin", "other", "zhuyin", "ㄅ"), false)));

    // Then
    val card =
        body("GET", CARDS + "/" + saved.path("id").asString(), learner, null, HttpStatus.OK)
            .path("card");
    assertEquals(saved.path("pronunciation"), card.path("pronunciation"));
    assertEquals("háng", card.path("pronunciation").get(1).asString());
    assertTrue(card.path("sentence").isNull(), card.toString());
  }

  private static void assertChineseReading(final JsonNode card) {
    val pronunciation = card.path("pronunciation").valueStream().map(JsonNode::asString).toList();
    assertEquals(List.of("yín", "háng", "hěn", "dà"), pronunciation);
    val pieces = card.path("sentence").path("readingPieces");
    assertEquals(4, pieces.size(), pieces.toString());
    assertEquals("yín háng", pieces.get(0).path("readings").path("pinyin").asString());
    assertEquals("ㄧㄣˊ ㄏㄤˊ", pieces.get(0).path("readings").path("zhuyin").asString());
    assertTrue(pieces.get(1).path("uncertain").asBoolean(), pieces.toString());
  }

  private void storeChineseReadings(final String transcript) throws Exception {
    storeReadings(
        transcript,
        line(piece("你好", Map.of("pinyin", "nǐ hǎo", "zhuyin", "ㄋㄧˇ ㄏㄠˇ"), false)),
        line(
            piece("银行", Map.of("pinyin", "yín háng", "zhuyin", "ㄧㄣˊ ㄏㄤˊ"), false),
            piece("很", Map.of("pinyin", "hěn", "zhuyin", "ㄏㄣˇ"), true),
            piece("大", Map.of("pinyin", "dà", "zhuyin", "ㄉㄚˋ"), false),
            piece("。", null, false)));
  }

  private void storeReadings(final String transcript, final Object... lines) throws Exception {
    val path = TRANSCRIPTS + "/" + transcript + "/readings";
    body("POST", path, learner(), null, HttpStatus.ACCEPTED);
    body(
        "PUT",
        path + "/result",
        worker(),
        Map.of("outcome", "READY", "engineVersion", 1, "lines", List.of(lines)),
        HttpStatus.OK);
  }

  private static Map<String, Object> line(final Object... pieces) {
    return Map.of("pieces", List.of(pieces));
  }

  private static Map<String, Object> piece(
      final String text, final Map<String, String> readings, final boolean uncertain) {
    val piece = new HashMap<String, Object>();
    piece.put("text", text);
    piece.put("readings", readings);
    piece.put("uncertain", uncertain);
    return piece;
  }

  private String readyTranscript(
      final String video, final String requested, final String captions, final String... lines)
      throws Exception {
    val id =
        body(
                "POST",
                TRANSCRIPTS,
                learner(),
                Map.of("videoId", video, "language", requested),
                HttpStatus.ACCEPTED)
            .path("id")
            .asString();
    val segments = new ArrayList<Map<String, Object>>();
    for (int index = 0; index < lines.length; index++) {
      segments.add(
          Map.of("startMs", index * 1_000, "endMs", index * 1_000 + 900, "text", lines[index]));
    }
    body(
        "PUT",
        TRANSCRIPTS + "/" + id + "/result",
        worker(),
        Map.of(
            "outcome",
            "READY",
            "track",
            Map.of("kind", "MANUAL", "sourceLanguage", captions),
            "segments",
            segments,
            "attempt",
            1),
        HttpStatus.OK);
    return id;
  }

  private JsonNode save(
      final String learner,
      final String video,
      final String transcript,
      final String language,
      final long startMs,
      final String sentence)
      throws Exception {
    return body(
        "POST",
        SENTENCES,
        learner,
        Map.of(
            "videoId",
            video,
            "transcriptId",
            transcript,
            "language",
            language,
            "startMs",
            startMs,
            "endMs",
            startMs + 900,
            "sentence",
            sentence),
        HttpStatus.CREATED);
  }

  private void send(
      final String method, final String path, final String token, final Object request)
      throws Exception {
    http.request(port, method, path, token, request);
  }

  private JsonNode body(
      final String method,
      final String path,
      final String token,
      final Object request,
      final HttpStatus expected)
      throws Exception {
    return http.assertJsonBody(http.request(port, method, path, token, request), expected.value());
  }

  private static String video() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }
}
