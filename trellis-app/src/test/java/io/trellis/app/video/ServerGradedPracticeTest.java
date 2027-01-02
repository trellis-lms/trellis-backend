package io.trellis.app.video;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** The server grades practice against its own copy of the sentence. */
@SecurityTestContext
@RequiredArgsConstructor
class ServerGradedPracticeTest {
  private static final String ANSWERS = "/api/video-practice/answers";
  private static final String REVIEW_ANSWERS = "/api/review/answers";
  private static final String CARDS = "/api/review/cards/";
  // "👨‍👩‍👧" is one character of 8 UTF-16 units, starting at offset 13.
  private static final String LINE = "The café was 👨‍👩‍👧 quiet";
  private static final long START_MS = 1_000;
  private static final long END_MS = 1_900;

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JdbcClient jdbc;

  private final String video = randomVideo();
  private final String learner = jwt(UUID.randomUUID().toString(), "learner");
  private String transcriptId;
  private String language = "en";

  @Test
  void aForgedScoreIsIgnoredAndTheDictationIsStoredAsTheServerGradedIt() throws Exception {
    // Given
    val forged = dictation("nothing right");
    forged.put("score", 100);
    forged.put("correctCount", 1);
    forged.put("sentence", "nothing right");

    // When
    val saved = record(forged);

    // Then
    assertEquals(0, saved.path("grading").path("score").asInt());
    assertEquals(
        "0|" + LINE + "|nothing right|answer-text/1",
        jdbc.sql(
                "SELECT score || '|' || sentence || '|' || typed_text || '|' || grader_version"
                    + " FROM video_practice_answer"
                    + " WHERE id = :id")
            .param("id", Long.parseLong(saved.path("id").asString()))
            .query(String.class)
            .single());
  }

  @Test
  void aFillInIsGradedBlankByBlankAndEachBlankIsStored() throws Exception {
    // Given a line in a language whose accents are part of the spelling
    language = "fr";
    val answer = fillIn(List.of(blank(0, 3, "the"), blank(4, 8, "cafe"), blank(9, 12, "wrong")));

    // When
    val saved = record(answer);

    // Then
    assertEquals(33, saved.path("grading").path("score").asInt());
    assertEquals(
        List.of(false, true, false),
        saved
            .path("grading")
            .path("blanks")
            .valueStream()
            .map(graded -> graded.path("accentSlip").asBoolean())
            .toList());
    assertEquals("café", saved.path("grading").path("blanks").path(1).path("expected").asString());
    assertEquals(
        List.of("0:3:The:true", "4:8:café:false", "9:12:was:false"),
        jdbc.sql(
                "SELECT start_offset || ':' || end_offset || ':' || expected || ':' ||"
                    + " is_correct FROM video_practice_blank WHERE answer_id = :id"
                    + " ORDER BY position")
            .param("id", Long.parseLong(saved.path("id").asString()))
            .query(String.class)
            .list());
    assertEquals(
        List.of("the", "cafe", "wrong"),
        http.assertJsonBody(send("GET", "/api/video-study/me/practice", null), 200)
            .path("items")
            .path(0)
            .path("answers")
            .valueStream()
            .map(given -> given.asString())
            .toList());
  }

  static List<List<Map<String, Object>>> refusedBlanks() {
    return List.of(
        List.of(blank(0, 3, "a"), blank(2, 8, "b")),
        List.of(blank(16, 21, "a")),
        List.of(blank(3, 8, "a")),
        List.of(blank(0, 1, "a"), blank(1, 2, "b"), blank(2, 3, "c"), blank(4, 5, "d")));
  }

  @ParameterizedTest
  @MethodSource("refusedBlanks")
  void blanksThatOverlapSplitACharacterTouchSpaceOrAreTooManyAreRefused(
      final List<Map<String, Object>> blanks) throws Exception {
    // Given
    val answer = fillIn(blanks);

    // When
    val response = send("POST", ANSWERS, answer);

    // Then
    assertEquals(400, response.statusCode(), response.body());
    assertTrue(response.body().contains("blanks"), response.body());
  }

  @Test
  void aSentenceTheServerDoesNotHoldCannotBeGraded() throws Exception {
    // Given
    val unknownTimes = dictation("The");
    unknownTimes.put("segmentEndMs", END_MS + 1);
    val noSource = dictation("The");
    noSource.remove("transcriptId");
    noSource.put("sentence", LINE);
    val selfRated = dictation(null);
    selfRated.remove("transcriptId");
    selfRated.put("kind", "SHADOWING");
    selfRated.put("selfRating", "OK");
    selfRated.put("sentence", "Only the browser holds this");

    // When
    val unknown = send("POST", ANSWERS, unknownTimes);
    val typed = send("POST", ANSWERS, noSource);
    val rated = send("POST", ANSWERS, selfRated);

    // Then
    assertEquals(422, unknown.statusCode(), unknown.body());
    assertTrue(unknown.body().contains("PRACTICE_SENTENCE_UNKNOWN"), unknown.body());
    assertEquals(422, typed.statusCode(), typed.body());
    assertEquals(201, rated.statusCode(), rated.body());
  }

  @Test
  void aSentenceCardTakesOnlyTheRatingItsExerciseAllows() throws Exception {
    // Given
    val cardId = missedCard();
    val exercise = dictation("nothing right");
    exercise.remove("transcriptId");
    exercise.put("reviewCardId", cardId);
    record(exercise);

    // When
    val known = rate(cardId, "GOOD");
    val missed = rate(cardId, "AGAIN");

    // Then
    assertEquals(400, known.statusCode(), known.body());
    assertTrue(known.body().contains("rating"), known.body());
    assertEquals(200, missed.statusCode(), missed.body());
  }

  @Test
  void aSentenceCardRatedWithoutAnExerciseIsLeftToTheLearner() throws Exception {
    // Given
    val cardId = missedCard();

    // When
    val response = rate(cardId, "GOOD");

    // Then
    assertEquals(200, response.statusCode(), response.body());
  }

  @Test
  void aTypedCardAnswerIsRightNearOrWrong() throws Exception {
    // Given
    val path = CARDS + missedCard() + "/check";

    // When
    val right = check(path, LINE);
    val near = check(path, "The cafe was 👨‍👩‍👧 quiet");
    val wrong = check(path, "something else");

    // Then
    assertEquals("RIGHT", right);
    assertEquals("NEAR", near);
    assertEquals("WRONG", wrong);
  }

  private String missedCard() throws Exception {
    return record(dictation("nothing right")).path("sentenceCard").path("cardId").asString();
  }

  private String check(final String path, final String typed) throws Exception {
    return http.assertJsonBody(send("POST", path, Map.of("typed", typed)), 200)
        .path("result")
        .asString();
  }

  private HttpResponse<String> rate(final String cardId, final String rating) throws Exception {
    val card = http.assertJsonBody(send("GET", CARDS + cardId, null), 200).path("card");
    return send(
        "POST",
        REVIEW_ANSWERS,
        Map.of(
            "clientReviewId",
            UUID.randomUUID().toString(),
            "cardId",
            cardId,
            "rating",
            rating,
            "expectedVersion",
            card.path("version").asLong()));
  }

  private String transcript() throws Exception {
    if (transcriptId == null) {
      transcriptId =
          ReadyTranscripts.createIn(
              language, http, port, video, new ReadyTranscripts.Line(START_MS, END_MS, LINE));
    }
    return transcriptId;
  }

  private Map<String, Object> dictation(final String typed) throws Exception {
    val answer = new HashMap<String, Object>();
    answer.put("videoId", video);
    answer.put("transcriptId", transcript());
    answer.put("language", language);
    answer.put("kind", "DICTATION");
    answer.put("segmentStartMs", START_MS);
    answer.put("segmentEndMs", END_MS);
    answer.put("typed", typed);
    return answer;
  }

  private Map<String, Object> fillIn(final List<Map<String, Object>> blanks) throws Exception {
    val answer = dictation(null);
    answer.put("kind", "FILL_BLANK");
    answer.put("blanks", blanks);
    return answer;
  }

  private static Map<String, Object> blank(final int start, final int end, final String typed) {
    return Map.of("start", start, "end", end, "typed", typed);
  }

  private JsonNode record(final Map<String, Object> answer) throws Exception {
    return http.assertJsonBody(send("POST", ANSWERS, answer), 201);
  }

  private HttpResponse<String> send(final String method, final String path, final Object body)
      throws Exception {
    return http.request(port, method, path, learner, body);
  }

  private static String randomVideo() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  }
}
