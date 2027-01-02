package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.ReadyTranscripts;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.LongStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class VideoPracticeHistoryTest {
  private static final String ANSWERS = "/api/video-practice/answers";
  private static final String ME = "/api/video-study/me";
  private static final String HISTORY = ME + "/practice";
  private static final String LEARNER_ROLE = "learner";
  private static final String LINE = "A sentence to practise";
  private static final long LINE_MS = 900;
  private static final String DICTATION = "DICTATION";
  private static final String FILL_BLANK = "FILL_BLANK";
  private static final String PROGRESS = "/api/review/progress";
  private static final Instant NOON = Instant.parse("2027-01-15T12:00:00Z");

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  private final MutableClock clock;

  private final String firstVideo = videoId();
  private final String secondVideo = videoId();
  private final Map<String, String> transcripts = new HashMap<>();

  @Test
  void aRetriedAnswerWithTheSameKeyIsStoredOnce() throws Exception {
    // Given
    val learner = learner();
    val headers = Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, UUID.randomUUID().toString());
    val answer = answer(firstVideo, DICTATION, 1_000, 90);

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
    val mismatched = answer(firstVideo, DICTATION, 1_000, 90);
    mismatched.put("transcriptId", transcriptOf(secondVideo));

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
    recorded.add(record(learner, firstVideo, DICTATION, 1_000, 10));
    recorded.add(record(learner, secondVideo, FILL_BLANK, 2_000, 20));
    recorded.add(record(learner, firstVideo, FILL_BLANK, 3_000, 30));
    recorded.add(record(learner, firstVideo, DICTATION, 4_000, 40));
    recorded.add(record(learner, secondVideo, DICTATION, 5_000, 50));

    // When
    val firstPage = history(learner, "?first=2");
    val secondPage = history(learner, "?first=2&after=" + cursorOf(firstPage));
    val lastPage = history(learner, "?first=2&after=" + cursorOf(secondPage));
    val ofVideo = history(learner, "?videoId=" + firstVideo);
    val ofKind = history(learner, "?videoId=" + firstVideo + "&kind=" + DICTATION);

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
    record(learner, firstVideo, DICTATION, 1_000, 10);
    val newestDictation = record(learner, firstVideo, DICTATION, 1_000, 80);
    val otherSegment = record(learner, firstVideo, DICTATION, 2_000, 60);
    val otherKind = record(learner, firstVideo, FILL_BLANK, 1_000, 70);
    record(learner, secondVideo, DICTATION, 1_000, 99);

    // When
    val latest =
        body(send("GET", ME + "/videos/" + firstVideo + "/practice/latest", learner, null));

    // Then
    val items = latest.path("items").valueStream().toList();
    assertEquals(3, items.size());
    assertEquals(
        List.of(newestDictation, otherSegment, otherKind).stream().sorted().toList(),
        items.stream().map(i -> i.path("id").asString()).sorted().toList());
    assertEquals(
        "Typed 80",
        items.stream()
            .filter(i -> i.path("id").asString().equals(newestDictation))
            .findFirst()
            .orElseThrow()
            .path("answers")
            .get(0)
            .asString());
  }

  @Test
  void anotherLearnerSeesNoneOfMyAnswers() throws Exception {
    // Given
    val owner = learner();
    val stranger = learner();
    record(owner, firstVideo, DICTATION, 1_000, 10);

    // When
    val strangerHistory = history(stranger, "");
    val strangerOfVideo = history(stranger, "?videoId=" + firstVideo);
    val strangerLatest =
        body(send("GET", ME + "/videos/" + firstVideo + "/practice/latest", stranger, null));

    // Then
    assertTrue(strangerHistory.path("items").isEmpty());
    assertTrue(strangerOfVideo.path("items").isEmpty());
    assertTrue(strangerLatest.path("items").isEmpty());
    assertEquals(1, history(owner, "").path("items").size());
  }

  @Test
  void aSecondAnswerOnTheSameDayLeavesTheStreakAlone() throws Exception {
    // Given
    at(NOON);
    val learner = learner();
    record(learner, firstVideo, DICTATION, 1_000, 10);

    // When
    record(learner, firstVideo, DICTATION, 2_000, 20);

    // Then
    assertEquals(1, streakOf(learner));
  }

  @Test
  void anAnswerTheDayAfterExtendsTheStreak() throws Exception {
    // Given
    val learner = learner();
    at(NOON.minus(1, ChronoUnit.DAYS));
    record(learner, firstVideo, DICTATION, 1_000, 10);

    // When
    at(NOON);
    record(learner, firstVideo, DICTATION, 2_000, 20);

    // Then
    assertEquals(2, streakOf(learner));
  }

  @Test
  void anAnswerAfterAGapRestartsTheStreak() throws Exception {
    // Given: two days in a row, then two days without study.
    val learner = learner();
    at(NOON.minus(4, ChronoUnit.DAYS));
    record(learner, firstVideo, DICTATION, 1_000, 10);
    at(NOON.minus(3, ChronoUnit.DAYS));
    record(learner, firstVideo, DICTATION, 2_000, 20);

    // When
    at(NOON);
    record(learner, firstVideo, DICTATION, 3_000, 30);

    // Then
    assertEquals(1, streakOf(learner));
  }

  private void at(final Instant instant) {
    clock.set(instant);
  }

  private int streakOf(final String bearer) throws Exception {
    return body(send("GET", PROGRESS, bearer, null)).path("streak").asInt();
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

  /** The transcript of a video, holding the same line at each of the first five seconds. */
  private String transcriptOf(final String videoId) throws Exception {
    val known = transcripts.get(videoId);
    if (known != null) {
      return known;
    }
    val lines =
        LongStream.rangeClosed(1, 5)
            .mapToObj(
                second -> new ReadyTranscripts.Line(second * 1_000, second * 1_000 + LINE_MS, LINE))
            .toArray(ReadyTranscripts.Line[]::new);
    val id = ReadyTranscripts.create(http, port, videoId, lines);
    transcripts.put(videoId, id);
    return id;
  }

  private Map<String, Object> answer(
      final String videoId, final String kind, final long startMs, final int score)
      throws Exception {
    val answer = new HashMap<String, Object>();
    answer.put("videoId", videoId);
    answer.put("language", "en");
    answer.put("kind", kind);
    answer.put("segmentStartMs", startMs);
    answer.put("segmentEndMs", startMs + LINE_MS);
    answer.put("transcriptId", transcriptOf(videoId));
    if (kind.equals(DICTATION)) {
      answer.put("typed", "Typed " + score);
    } else {
      answer.put("blanks", List.of(Map.of("start", 2, "end", 10, "typed", "Typed " + score)));
    }
    return answer;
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

  private static String videoId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  }

  private static String learner() {
    return jwt(UUID.randomUUID().toString(), LEARNER_ROLE);
  }
}
