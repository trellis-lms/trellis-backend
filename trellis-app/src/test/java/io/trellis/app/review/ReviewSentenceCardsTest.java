package io.trellis.app.review;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.ReadyTranscripts;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class ReviewSentenceCardsTest {
  private static final String ANSWERS = "/api/video-practice/answers";
  private static final String SENTENCES = "/api/review/sentences";
  private static final String SETTINGS = "/api/review/settings";
  private static final String SENTENCE = "The harbor was quiet at dawn.";
  private static final String SAME_SENTENCE = "the harbor was quiet, at dawn";
  private static final long SENTENCE_MS = 12_000;
  private static final long SAME_SENTENCE_MS = 20_000;
  private static final long DURATION_MS = 3_500;
  private static final String DICTATION = "DICTATION";
  private static final String SHADOWING = "SHADOWING";
  private static final String MISSED_TYPED = "nothing";
  private static final String SHAKY_TYPED = "the harbor was quiet";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  private final JdbcClient jdbc;

  private final String video = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  private String transcriptId;

  @Test
  void aMissMakesOneSentenceCardHoweverOftenItIsMissed() throws Exception {
    // Given
    val learner = learner();

    // When
    val first = answer(learner, DICTATION, MISSED_TYPED, null, SENTENCE);
    val again = answer(learner, DICTATION, MISSED_TYPED, null, SAME_SENTENCE);

    // Then
    assertEquals("MISSED", first.path("outcome").asString());
    assertTrue(first.path("sentenceCard").path("created").asBoolean());
    assertEquals(
        first.path("sentenceCard").path("cardId").asString(),
        again.path("sentenceCard").path("cardId").asString());
    assertEquals(false, again.path("sentenceCard").path("created").asBoolean());
    val saved =
        body(send("GET", "/api/review/videos/" + video + "/saved", learner, null))
            .path("sentences");
    assertEquals(1, saved.size());
    assertEquals("Bến cảng.", saved.get(0).path("translation").asString());
  }

  @Test
  void aSavedSentenceTakesTheVideosOwnTitleCutToWhatACardKeeps() throws Exception {
    // Given a video whose own title is longer than a card keeps
    val learner = learner();
    val video = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    jdbc.sql(
            "INSERT INTO video_source (youtube_video_id, title, created_at, updated_at)"
                + " VALUES (:video, :title, now(), now())")
        .param("video", video)
        .param("title", "t".repeat(400))
        .update();
    val request = sentence();
    request.put("videoId", video);
    request.put("videoTitle", "A lesson");

    // When
    val response = send("POST", SENTENCES, learner, request);

    // Then
    assertEquals(
        "t".repeat(300),
        body(response).path("sentence").path("videoTitle").asString(),
        response.body());
  }

  @Test
  void twoShakyAnswersInARowMakeACardAndAFineOneBetweenThemDoesNot() throws Exception {
    // Given
    val learner = learner();
    val other = learner();

    // When
    val shaky = answer(learner, SHADOWING, null, "OK", SENTENCE);
    val fine = answer(learner, SHADOWING, null, "GOOD", SENTENCE);
    val shakyAgain = answer(learner, DICTATION, SHAKY_TYPED, null, SENTENCE);
    answer(other, DICTATION, SHAKY_TYPED, null, SENTENCE);
    val second = answer(other, "LISTEN_REPEAT", null, "OK", SENTENCE);

    // Then
    assertEquals("SHAKY", shaky.path("outcome").asString());
    assertEquals("FINE", fine.path("outcome").asString());
    for (val response : List.of(shaky, fine, shakyAgain)) {
      assertTrue(response.path("sentenceCard").isNull(), response.toString());
    }
    assertTrue(second.path("sentenceCard").path("created").asBoolean());
  }

  @Test
  void withAutomaticCardsOffAMissMakesNoCardButASaveStillDoes() throws Exception {
    // Given
    val learner = learner();
    val settings = send("GET", SETTINGS, learner, null);
    send(
        "PUT",
        SETTINGS,
        learner,
        Map.of("sentenceCardsAutomatic", false, "sentenceCardsPerDay", 5),
        Map.of(
            HttpHeaders.IF_MATCH, settings.headers().firstValue(HttpHeaders.ETAG).orElseThrow()));

    // When
    val missed = answer(learner, DICTATION, MISSED_TYPED, null, SENTENCE);
    val saved = send("POST", SENTENCES, learner, sentence());

    // Then
    assertTrue(missed.path("sentenceCard").isNull());
    assertEquals(HttpStatus.CREATED.value(), saved.statusCode(), saved.body());
  }

  @Test
  void aSentenceThePracticeWouldMakeAgainCannotBeUnsaved() throws Exception {
    // Given
    val learner = learner();
    val card = answer(learner, DICTATION, MISSED_TYPED, null, SENTENCE).path("sentenceCard");

    // When
    val kept = send("DELETE", SENTENCES + "/" + card.path("cardId").asString(), learner, null);
    answer(learner, DICTATION, SENTENCE, null, SENTENCE);
    val removed = send("DELETE", SENTENCES + "/" + card.path("cardId").asString(), learner, null);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), kept.statusCode(), kept.body());
    assertEquals(HttpStatus.NO_CONTENT.value(), removed.statusCode(), removed.body());
  }

  @Test
  void aSelfRatedKindNeedsItsRatingAndATypedKindRefusesOne() throws Exception {
    // Given
    val learner = learner();

    // When
    val unrated = send("POST", ANSWERS, learner, practice(SHADOWING, null, null, SENTENCE));
    val rated = send("POST", ANSWERS, learner, practice(DICTATION, SENTENCE, "GOOD", SENTENCE));

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), unrated.statusCode(), unrated.body());
    assertEquals(HttpStatus.BAD_REQUEST.value(), rated.statusCode(), rated.body());
  }

  private JsonNode answer(
      final String learner,
      final String kind,
      final String typed,
      final String selfRating,
      final String sentence)
      throws Exception {
    val response = send("POST", ANSWERS, learner, practice(kind, typed, selfRating, sentence));
    assertEquals(HttpStatus.CREATED.value(), response.statusCode(), response.body());
    return body(response);
  }

  private Map<String, Object> practice(
      final String kind, final String typed, final String selfRating, final String sentence)
      throws Exception {
    val startMs = sentence.equals(SENTENCE) ? SENTENCE_MS : SAME_SENTENCE_MS;
    val body = new HashMap<String, Object>();
    body.put("videoId", video);
    body.put("language", "en");
    body.put("kind", kind);
    body.put("transcriptId", transcript());
    body.put("segmentStartMs", startMs);
    body.put("segmentEndMs", startMs + DURATION_MS);
    body.put("typed", typed);
    body.put("selfRating", selfRating);
    body.put("translation", "Bến cảng.");
    body.put("videoTitle", "A walk by the sea");
    return body;
  }

  private String transcript() throws Exception {
    if (transcriptId == null) {
      transcriptId =
          ReadyTranscripts.create(
              http,
              port,
              video,
              new ReadyTranscripts.Line(SENTENCE_MS, SENTENCE_MS + DURATION_MS, SENTENCE),
              new ReadyTranscripts.Line(
                  SAME_SENTENCE_MS, SAME_SENTENCE_MS + DURATION_MS, SAME_SENTENCE));
    }
    return transcriptId;
  }

  private Map<String, Object> sentence() {
    val body = new HashMap<String, Object>();
    body.put("videoId", video);
    body.put("startMs", 12_000);
    body.put("endMs", 15_500);
    body.put("sentence", SENTENCE);
    body.put("language", "en");
    return body;
  }

  private HttpResponse<String> send(
      final String method, final String path, final String bearer, final Object body)
      throws Exception {
    return http.request(port, method, path, bearer, body);
  }

  private HttpResponse<String> send(
      final String method,
      final String path,
      final String bearer,
      final Object body,
      final Map<String, String> headers)
      throws Exception {
    return http.request(port, method, path, bearer, body, headers);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), "learner");
  }
}
