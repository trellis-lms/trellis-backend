package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
// The video endpoints are released behind a flag that is off unless an environment opts in.
@TestPropertySource(properties = "trellis.features.video-transcripts.enabled=true")
@RequiredArgsConstructor
class VideoPracticeHistoryTest {
  private static final String ANSWERS = "/api/video-practice/answers";
  private static final String ME = "/api/video-study/me";
  private static final String HISTORY = ME + "/practice";
  private static final String TRANSCRIPTS = "/api/video-transcripts";
  private static final String LEARNER_ROLE = "learner";
  private static final String FIRST_VIDEO = "aaaaaaaaaaa";
  private static final String SECOND_VIDEO = "bbbbbbbbbbb";
  private static final String DICTATION = "DICTATION";
  private static final String FILL_BLANK = "FILL_BLANK";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  // Setting a streak back in time and reading it has no repository API; this is test data only.
  private final JdbcClient jdbc;

  @Test
  void aRetriedAnswerWithTheSameKeyIsStoredOnce() throws Exception {
    // Given
    val learner = learner();
    val headers = Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, UUID.randomUUID().toString());
    val answer = answer(FIRST_VIDEO, DICTATION, 1_000, 90);

    // When
    val first = http.request(port, "POST", ANSWERS, learner, answer, headers);
    val retry = http.request(port, "POST", ANSWERS, learner, answer, headers);

    // Then
    assertEquals(HttpStatus.CREATED.value(), first.statusCode(), first.body());
    assertEquals(body(first).path("id").asString(), body(retry).path("id").asString());
    assertEquals(1, history(learner, "").path("items").size());
  }

  @Test
  void aTranscriptOfAnotherVideoIsRefusedWithAFieldError() throws Exception {
    // Given
    val learner = learner();
    val transcript = body(send("POST", TRANSCRIPTS, learner, requestTranscript(SECOND_VIDEO)));
    val mismatched = answer(FIRST_VIDEO, DICTATION, 1_000, 90);
    mismatched.put("transcriptId", transcript.path("id").asString());

    // When
    val response = send("POST", ANSWERS, learner, mismatched);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode(), response.body());
    assertTrue(response.body().contains("transcriptId"), response.body());
    assertTrue(history(learner, "").path("items").isEmpty());
  }

  @Test
  void theHistoryPagesNewestFirstAndFiltersByVideoAndKind() throws Exception {
    // Given
    val learner = learner();
    val recorded = new ArrayList<String>();
    recorded.add(record(learner, FIRST_VIDEO, DICTATION, 1_000, 10));
    recorded.add(record(learner, SECOND_VIDEO, FILL_BLANK, 2_000, 20));
    recorded.add(record(learner, FIRST_VIDEO, FILL_BLANK, 3_000, 30));
    recorded.add(record(learner, FIRST_VIDEO, DICTATION, 4_000, 40));
    recorded.add(record(learner, SECOND_VIDEO, DICTATION, 5_000, 50));

    // When
    val firstPage = history(learner, "?first=2");
    val secondPage = history(learner, "?first=2&after=" + cursorOf(firstPage));
    val lastPage = history(learner, "?first=2&after=" + cursorOf(secondPage));
    val ofVideo = history(learner, "?videoId=" + FIRST_VIDEO);
    val ofKind = history(learner, "?videoId=" + FIRST_VIDEO + "&kind=" + DICTATION);

    // Then
    assertEquals(List.of(recorded.get(4), recorded.get(3)), idsOf(firstPage));
    assertTrue(firstPage.path("hasNext").asBoolean());
    assertEquals(List.of(recorded.get(2), recorded.get(1)), idsOf(secondPage));
    assertEquals(List.of(recorded.get(0)), idsOf(lastPage));
    assertFalse(lastPage.path("hasNext").asBoolean());
    assertEquals(List.of(recorded.get(3), recorded.get(2), recorded.get(0)), idsOf(ofVideo));
    assertEquals(List.of(recorded.get(3), recorded.get(0)), idsOf(ofKind));
    assertEquals(
        List.of("Typed 40", "Typed 30"),
        ofVideo
            .path("items")
            .valueStream()
            .limit(2)
            .map(i -> i.path("answers").get(0).asString())
            .toList());
  }

  @Test
  void theLatestReadKeepsTheNewestAnswerOfEachKindAndSegment() throws Exception {
    // Given
    val learner = learner();
    record(learner, FIRST_VIDEO, DICTATION, 1_000, 10);
    val newestDictation = record(learner, FIRST_VIDEO, DICTATION, 1_000, 80);
    val otherSegment = record(learner, FIRST_VIDEO, DICTATION, 2_000, 60);
    val otherKind = record(learner, FIRST_VIDEO, FILL_BLANK, 1_000, 70);
    record(learner, SECOND_VIDEO, DICTATION, 1_000, 99);

    // When
    val latest =
        body(send("GET", ME + "/videos/" + FIRST_VIDEO + "/practice/latest", learner, null));

    // Then
    val items = latest.path("items").valueStream().toList();
    assertEquals(3, items.size());
    assertEquals(
        List.of(newestDictation, otherSegment, otherKind).stream().sorted().toList(),
        items.stream().map(i -> i.path("id").asString()).sorted().toList());
    assertEquals(
        80,
        items.stream()
            .filter(i -> i.path("id").asString().equals(newestDictation))
            .findFirst()
            .orElseThrow()
            .path("score")
            .asInt());
  }

  @Test
  void anotherLearnerSeesNoneOfMyAnswers() throws Exception {
    // Given
    val owner = learner();
    val stranger = learner();
    record(owner, FIRST_VIDEO, DICTATION, 1_000, 10);

    // When
    val strangerHistory = history(stranger, "");
    val strangerOfVideo = history(stranger, "?videoId=" + FIRST_VIDEO);
    val strangerLatest =
        body(send("GET", ME + "/videos/" + FIRST_VIDEO + "/practice/latest", stranger, null));

    // Then
    assertTrue(strangerHistory.path("items").isEmpty());
    assertTrue(strangerOfVideo.path("items").isEmpty());
    assertTrue(strangerLatest.path("items").isEmpty());
    assertEquals(1, history(owner, "").path("items").size());
  }

  @Test
  void aSecondAnswerOnTheSameDayLeavesTheStreakAlone() throws Exception {
    // Given
    val learner = learner();
    val first = record(learner, FIRST_VIDEO, DICTATION, 1_000, 10);

    // When
    record(learner, FIRST_VIDEO, DICTATION, 2_000, 20);

    // Then
    val streak = streakOf(first);
    assertEquals(1, streak.current());
    assertEquals(1, streak.longest());
    assertEquals(studyDateOf(first), streak.lastStudyDate());
  }

  @Test
  void anAnswerTheDayAfterExtendsTheStreak() throws Exception {
    // Given
    val learner = learner();
    val first = record(learner, FIRST_VIDEO, DICTATION, 1_000, 10);
    val today = studyDateOf(first);
    setStreak(first, 3, 5, today.minusDays(1));

    // When
    record(learner, FIRST_VIDEO, DICTATION, 2_000, 20);

    // Then
    val streak = streakOf(first);
    assertEquals(4, streak.current());
    assertEquals(5, streak.longest());
    assertEquals(today, streak.lastStudyDate());
  }

  @Test
  void anAnswerAfterAGapRestartsTheStreakAndKeepsTheLongest() throws Exception {
    // Given
    val learner = learner();
    val first = record(learner, FIRST_VIDEO, DICTATION, 1_000, 10);
    val today = studyDateOf(first);
    setStreak(first, 4, 6, today.minusDays(3));

    // When
    record(learner, FIRST_VIDEO, DICTATION, 2_000, 20);

    // Then
    val streak = streakOf(first);
    assertEquals(1, streak.current());
    assertEquals(6, streak.longest());
    assertEquals(today, streak.lastStudyDate());
  }

  private record Streak(int current, int longest, LocalDate lastStudyDate) {}

  private Streak streakOf(final String answerId) {
    return jdbc.sql(
            """
            SELECT l.current_streak, l.longest_streak, l.last_study_date
              FROM video_learner l
              JOIN video_practice_answer a ON a.learner_id = l.id
             WHERE a.id = :id
            """)
        .param("id", Long.parseLong(answerId))
        .query(
            (rs, row) -> new Streak(rs.getInt(1), rs.getInt(2), rs.getObject(3, LocalDate.class)))
        .single();
  }

  private LocalDate studyDateOf(final String answerId) {
    return jdbc.sql("SELECT study_date FROM video_practice_answer WHERE id = :id")
        .param("id", Long.parseLong(answerId))
        .query(LocalDate.class)
        .single();
  }

  private void setStreak(
      final String answerId, final int current, final int longest, final LocalDate lastDay) {
    jdbc.sql(
            """
            UPDATE video_learner
               SET current_streak = :current, longest_streak = :longest, last_study_date = :last
             WHERE id = (SELECT learner_id FROM video_practice_answer WHERE id = :id)
            """)
        .param("current", current)
        .param("longest", longest)
        .param("last", lastDay)
        .param("id", Long.parseLong(answerId))
        .update();
  }

  /** Records an answer whose typed text names its score, and returns the new answer's id. */
  private String record(
      final String bearer,
      final String videoId,
      final String kind,
      final long startMs,
      final int score)
      throws Exception {
    val response = send("POST", ANSWERS, bearer, answer(videoId, kind, startMs, score));
    assertEquals(HttpStatus.CREATED.value(), response.statusCode(), response.body());
    return body(response).path("id").asString();
  }

  private static Map<String, Object> answer(
      final String videoId, final String kind, final long startMs, final int score) {
    val answer = new java.util.HashMap<String, Object>();
    answer.put("videoId", videoId);
    answer.put("language", "en");
    answer.put("kind", kind);
    answer.put("segmentStartMs", startMs);
    answer.put("segmentEndMs", startMs + 1_500);
    answer.put("sentence", "A sentence to practise");
    answer.put("answers", List.of("Typed " + score));
    answer.put("correctCount", 1);
    answer.put("totalCount", 2);
    answer.put("score", score);
    return answer;
  }

  private static Map<String, Object> requestTranscript(final String videoId) {
    return Map.of("videoId", videoId, "language", "en");
  }

  private JsonNode history(final String bearer, final String query) throws Exception {
    return body(send("GET", HISTORY + query, bearer, null));
  }

  private static String cursorOf(final JsonNode page) {
    return page.path("nextCursor").asString().replace("=", "%3D");
  }

  private static List<String> idsOf(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("id").asString()).toList();
  }

  private HttpResponse<String> send(
      final String method, final String path, final String bearer, final Object body)
      throws Exception {
    return http.request(port, method, path, bearer, body);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), LEARNER_ROLE);
  }
}
