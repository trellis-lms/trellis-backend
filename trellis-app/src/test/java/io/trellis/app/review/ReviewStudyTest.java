package io.trellis.app.review;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class ReviewStudyTest {
  private static final String QUEUE = "/api/review/queue";
  private static final String ANSWERS = "/api/review/answers";
  private static final String CARD_ACTIONS = "/api/review/cards/actions";
  private static final String DECKS = "/api/review/decks";
  private static final String TOPICS = "/api/review/topics";
  private static final String FORECAST = "/api/review/forecast";
  private static final String SETTINGS = "/api/review/settings";
  private static final String ME_SETTINGS = "/api/video-study/me/settings";
  private static final String LEARNER_ROLE = "learner";
  private static final String GOOD = "GOOD";
  private static final String AGAIN = "AGAIN";
  private static final String WORD = "WORD";
  private static final String SENTENCE = "SENTENCE";
  private static final String VIDEO = "aaaaaaaaaaa";
  private static final String HO_CHI_MINH = "Asia/Ho_Chi_Minh";
  private static final int PARALLEL = 20;

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  private final MutableClock clock;
  // Cards come from the save endpoints of a later change; here they are test data only.
  private final JdbcClient jdbc;

  @Test
  void aRetriedAnswerIsStoredOnceAndEveryRetryGetsTheSameAnswer() throws Exception {
    // Given
    val learner = Learner.create();
    val learnerId = learnerIdOf(learner);
    val cardId = insertCard(learnerId, WORD, "harbor", clock.instant());
    val answer = answer(UUID.randomUUID().toString(), cardId, GOOD, 0);

    // When: the same answer is sent twenty times at once.
    val responses = parallel(PARALLEL, () -> send("POST", ANSWERS, learner.bearer(), answer));

    // Then
    val dueAfter = new ArrayList<String>();
    for (val response : responses) {
      assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
      dueAfter.add(body(response).path("answer").path("dueAfter").asString());
    }
    assertEquals(1, dueAfter.stream().distinct().count(), dueAfter.toString());
    assertEquals(1, logCount(cardId));
    assertEquals(1, cardVersion(cardId));
  }

  @Test
  void twoDevicesAnsweringTheSameVersionStoreOneAnswerAndTheOtherIsTold() throws Exception {
    // Given
    val learner = Learner.create();
    val cardId = insertCard(learnerIdOf(learner), WORD, "harbor", clock.instant());
    val phone = answer(UUID.randomUUID().toString(), cardId, GOOD, 0);
    val laptop = answer(UUID.randomUUID().toString(), cardId, AGAIN, 0);

    // When
    val responses =
        parallel(
            2,
            List.of(
                () -> send("POST", ANSWERS, learner.bearer(), phone),
                () -> send("POST", ANSWERS, learner.bearer(), laptop)));

    // Then
    val statuses = responses.stream().map(HttpResponse::statusCode).sorted().toList();
    assertEquals(List.of(HttpStatus.OK.value(), HttpStatus.CONFLICT.value()), statuses);
    val refused =
        responses.stream().filter(r -> r.statusCode() == HttpStatus.CONFLICT.value()).findFirst();
    assertEquals("REVIEW_CARD_CHANGED", body(refused.orElseThrow()).path("code").asString());
    assertEquals("1", body(refused.orElseThrow()).path("version").asString());
    assertEquals(1, logCount(cardId));
  }

  @Test
  void theServerSchedulesTheAnswerAsThePreviewSaidAndIgnoresAClientSchedule() throws Exception {
    // Given
    clock.freeze();
    val learner = Learner.create();
    val cardId = insertCard(learnerIdOf(learner), WORD, "harbor", clock.instant());
    val queued = queueCard(learner, cardId);
    val preview = previewOf(queued, GOOD);
    val answer = answer(UUID.randomUUID().toString(), cardId, GOOD, 0);
    answer.put("dueAt", "2099-01-01T00:00:00Z");
    answer.put("state", "REVIEW");

    // When
    val response = send("POST", ANSWERS, learner.bearer(), answer);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    val card = body(response).path("card");
    assertEquals(preview.path("dueAt").asString(), card.path("dueAt").asString());
    assertEquals("LEARNING", card.path("state").asString());
    assertEquals(1, card.path("version").asLong());
    assertEquals(4, card.path("previews").size());
  }

  @Test
  void anotherLearnersCardIsNotFound() throws Exception {
    // Given
    val owner = Learner.create();
    val other = Learner.create();
    val cardId = insertCard(learnerIdOf(owner), WORD, "harbor", clock.instant());

    // When
    val response =
        send(
            "POST", ANSWERS, other.bearer(), answer(UUID.randomUUID().toString(), cardId, GOOD, 0));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
    assertEquals("REVIEW_CARD_NOT_FOUND", body(response).path("code").asString());
    assertEquals(0, logCount(cardId));
  }

  @Test
  void anAnswerIdReusedForAnotherCardIsRefused() throws Exception {
    // Given
    val learner = Learner.create();
    val learnerId = learnerIdOf(learner);
    val first = insertCard(learnerId, WORD, "harbor", clock.instant());
    val second = insertCard(learnerId, WORD, "passion", clock.instant());
    val clientReviewId = UUID.randomUUID().toString();
    assertEquals(
        HttpStatus.OK.value(),
        send("POST", ANSWERS, learner.bearer(), answer(clientReviewId, first, GOOD, 0))
            .statusCode());

    // When
    val response = send("POST", ANSWERS, learner.bearer(), answer(clientReviewId, second, GOOD, 0));

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals("REVIEW_ANSWER_ID_REUSED", body(response).path("code").asString());
    assertEquals(0, logCount(second));
  }

  @Test
  void onlyTheNewestAnswerCanBeUndoneOnceAndItIsMarkedNotDeleted() throws Exception {
    // Given
    val learner = Learner.create();
    val learnerId = learnerIdOf(learner);
    val harbor = insertCard(learnerId, WORD, "harbor", clock.instant());
    val passion = insertCard(learnerId, WORD, "passion", clock.instant());
    val older = UUID.randomUUID().toString();
    val newest = UUID.randomUUID().toString();
    send("POST", ANSWERS, learner.bearer(), answer(older, harbor, GOOD, 0));
    send("POST", ANSWERS, learner.bearer(), answer(newest, passion, GOOD, 0));

    // When
    val olderUndo = send("POST", undoPath(older), learner.bearer(), null);
    val newestUndo = send("POST", undoPath(newest), learner.bearer(), null);
    val secondUndo = send("POST", undoPath(newest), learner.bearer(), null);
    val unknownUndo = send("POST", undoPath(UUID.randomUUID().toString()), learner.bearer(), null);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), olderUndo.statusCode(), olderUndo.body());
    assertEquals("REVIEW_UNDO_REFUSED", body(olderUndo).path("code").asString());
    assertEquals(HttpStatus.OK.value(), newestUndo.statusCode(), newestUndo.body());
    assertEquals("NEW", body(newestUndo).path("state").asString());
    assertEquals(2, body(newestUndo).path("version").asLong());
    assertEquals(HttpStatus.CONFLICT.value(), secondUndo.statusCode(), secondUndo.body());
    assertEquals(HttpStatus.NOT_FOUND.value(), unknownUndo.statusCode(), unknownUndo.body());
    assertEquals(1, logCount(passion));
    assertTrue(isUndone(newest));
    assertFalse(isUndone(older));
  }

  @Test
  void anUndoneAnswerNoLongerCountsAgainstTodaysNewCards() throws Exception {
    // Given
    val learner = Learner.create();
    val cardId = insertCard(learnerIdOf(learner), WORD, "harbor", clock.instant());
    val clientReviewId = UUID.randomUUID().toString();
    send("POST", ANSWERS, learner.bearer(), answer(clientReviewId, cardId, GOOD, 0));
    val afterAnswer = queue(learner, "");

    // When
    send("POST", undoPath(clientReviewId), learner.bearer(), null);
    val afterUndo = queue(learner, "");

    // Then
    assertEquals(9, afterAnswer.path("left").path("newCards").asInt());
    assertEquals(10, afterUndo.path("left").path("newCards").asInt());
    assertEquals(1, afterUndo.path("counts").path("newCards").asInt());
  }

  @Test
  void newSentenceCardsStayInsideTheSentenceSettingAndExtraNewOpensMore() throws Exception {
    // Given: three new sentences, the setting allows two a day.
    val learner = Learner.create();
    val learnerId = learnerIdOf(learner);
    val start = clock.instant().minus(1, ChronoUnit.HOURS);
    for (int index = 0; index < 3; index++) {
      insertCard(learnerId, SENTENCE, "line " + index, start.plusSeconds(index));
    }
    insertCard(learnerId, WORD, "harbor", start.plusSeconds(10));
    val settings = send("GET", SETTINGS, learner.bearer(), null);
    val saved =
        send(
            "PUT",
            SETTINGS,
            learner.bearer(),
            Map.of("sentenceCardsAutomatic", true, "sentenceCardsPerDay", 2),
            Map.of(
                HttpHeaders.IF_MATCH,
                settings.headers().firstValue(HttpHeaders.ETAG).orElseThrow()));
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());

    // When
    val today = queue(learner, "");
    val extra = queue(learner, "?extraNew=true");

    // Then
    assertEquals(List.of(SENTENCE, SENTENCE, WORD), typesOf(today));
    assertEquals(List.of(SENTENCE, SENTENCE, SENTENCE, WORD), typesOf(extra));
  }

  @Test
  void aSuspendedOrBuriedCardIsNotAsked() throws Exception {
    // Given
    val learner = Learner.create();
    val learnerId = learnerIdOf(learner);
    val suspended = insertCard(learnerId, WORD, "harbor", clock.instant());
    val buried = insertCard(learnerId, WORD, "passion", clock.instant());
    val asked = insertCard(learnerId, WORD, "river", clock.instant());
    jdbc.sql("UPDATE review_card SET suspended_at = now() WHERE id = :id")
        .param("id", Long.parseLong(suspended))
        .update();
    jdbc.sql("UPDATE review_card SET buried_until = now() + INTERVAL '1 day' WHERE id = :id")
        .param("id", Long.parseLong(buried))
        .update();

    // When
    val today = queue(learner, "");
    val answerSuspended =
        send(
            "POST",
            ANSWERS,
            learner.bearer(),
            answer(UUID.randomUUID().toString(), suspended, GOOD, 0));

    // Then
    assertEquals(
        List.of(asked),
        today.path("batch").valueStream().map(card -> card.path("id").asString()).toList());
    assertEquals(HttpStatus.CONFLICT.value(), answerSuspended.statusCode());
    assertEquals("REVIEW_CARD_CHANGED", body(answerSuspended).path("code").asString());
  }

  @Test
  void aBuriedReviewOrLearningCardLeavesTodayEverywhereAndIsDueTomorrow() throws Exception {
    // Given
    val learner = Learner.create();
    send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", HO_CHI_MINH));
    val learnerId = learnerIdOf(learner);
    clock.set(LocalDateTime.of(2027, 1, 15, 12, 0).atZone(ZoneId.of(HO_CHI_MINH)).toInstant());
    val review = insertCard(learnerId, WORD, "review", clock.instant());
    val learning = insertCard(learnerId, WORD, "learning", clock.instant());
    schedule(review, "REVIEW");
    schedule(learning, "LEARNING");
    jdbc.sql("UPDATE review_card SET topic = 'TRAVEL' WHERE learner_id = :learnerId")
        .param("learnerId", learnerId)
        .update();
    val before = queue(learner, "").path("counts");
    val deckBefore = ok(DECKS, learner).get(0).path("due").asInt();
    val topicBefore = ok(TOPICS, learner).path("topics").get(0).path("today").asInt();

    // When
    bury(learner, review, learning);
    val queue = queue(learner, "");

    // Then
    assertEquals(1, before.path("reviews").asInt());
    assertEquals(1, before.path("learning").asInt());
    assertEquals(2, deckBefore);
    assertEquals(2, topicBefore);
    assertTrue(queue.path("batch").isEmpty());
    assertEquals(0, queue.path("counts").path("reviews").asInt());
    assertEquals(0, queue.path("counts").path("learning").asInt());
    assertEquals(0, ok(DECKS, learner).get(0).path("due").asInt());
    assertEquals(0, ok(TOPICS, learner).path("topics").get(0).path("today").asInt());
    val forecast = ok(FORECAST + "?days=2", learner);
    assertEquals(0, forecast.get(0).path("count").asInt());
    assertEquals(2, forecast.get(1).path("count").asInt());
  }

  @Test
  void aLearningCardBuriedShortlyBefore4amIsNotAskedAheadOfTheNewDay() throws Exception {
    // Given: the next study day starts inside the learn-ahead window.
    val learner = Learner.create();
    val zone = ZoneId.of(HO_CHI_MINH);
    send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", HO_CHI_MINH));
    val learnerId = learnerIdOf(learner);
    val day = LocalDate.of(2027, 1, 15);
    clock.set(day.atTime(3, 55).atZone(zone).toInstant());
    val learning = insertCard(learnerId, WORD, "learning", clock.instant());
    schedule(learning, "LEARNING");
    bury(learner, learning);

    // When
    val buried = queue(learner, "");
    clock.set(day.atTime(4, 0).atZone(zone).toInstant());
    val back = queue(learner, "");

    // Then
    assertTrue(buried.path("batch").isEmpty());
    assertEquals(1, back.path("counts").path("learning").asInt());
  }

  @Test
  void anAnswerJustBefore4amCountsForThePreviousStudyDay() throws Exception {
    // Given
    val learner = Learner.create();
    val zone = ZoneId.of(HO_CHI_MINH);
    send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", HO_CHI_MINH));
    val learnerId = learnerIdOf(learner);
    val night = LocalDate.of(2026, 12, 20);
    val beforeFour = LocalDateTime.of(night.plusDays(1), java.time.LocalTime.of(3, 59));
    val afterFour = beforeFour.plusMinutes(2);
    val first =
        insertCard(learnerId, WORD, "harbor", beforeFour.minusHours(1).atZone(zone).toInstant());
    val second =
        insertCard(learnerId, WORD, "passion", beforeFour.minusHours(1).atZone(zone).toInstant());
    val early = UUID.randomUUID().toString();
    val late = UUID.randomUUID().toString();

    // When
    clock.set(beforeFour.atZone(zone).toInstant());
    send("POST", ANSWERS, learner.bearer(), answer(early, first, GOOD, 0));
    clock.set(afterFour.atZone(zone).toInstant());
    send("POST", ANSWERS, learner.bearer(), answer(late, second, GOOD, 0));
    val queue = queue(learner, "");

    // Then
    assertEquals(night, studyDateOf(early));
    assertEquals(night.plusDays(1), studyDateOf(late));
    assertEquals(night.plusDays(1).toString(), queue.path("studyDay").asString());
    assertEquals(9, queue.path("left").path("newCards").asInt());
  }

  @Test
  void theSentenceSettingIsCheckedAndGuardedByItsVersion() throws Exception {
    // Given
    val learner = Learner.create();
    val read = send("GET", SETTINGS, learner.bearer(), null);
    val etag = read.headers().firstValue(HttpHeaders.ETAG).orElseThrow();
    val ifMatch = Map.of(HttpHeaders.IF_MATCH, etag);

    // When
    val tooMany =
        send(
            "PUT",
            SETTINGS,
            learner.bearer(),
            Map.of("sentenceCardsAutomatic", true, "sentenceCardsPerDay", 21),
            ifMatch);
    val saved =
        send(
            "PUT",
            SETTINGS,
            learner.bearer(),
            Map.of("sentenceCardsAutomatic", false, "sentenceCardsPerDay", 3),
            ifMatch);
    val stale =
        send(
            "PUT",
            SETTINGS,
            learner.bearer(),
            Map.of("sentenceCardsAutomatic", true, "sentenceCardsPerDay", 4),
            ifMatch);

    // Then
    assertEquals(HttpStatus.OK.value(), read.statusCode(), read.body());
    assertEquals(10, body(read).path("newPerDay").asInt());
    assertEquals(100, body(read).path("reviewsPerDay").asInt());
    assertEquals(5, body(read).path("sentenceCardsPerDay").asInt());
    assertEquals(HttpStatus.BAD_REQUEST.value(), tooMany.statusCode(), tooMany.body());
    assertTrue(tooMany.body().contains("sentenceCardsPerDay"), tooMany.body());
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    assertEquals(3, body(saved).path("sentenceCardsPerDay").asInt());
    assertEquals(HttpStatus.PRECONDITION_FAILED.value(), stale.statusCode(), stale.body());
  }

  private record Learner(String subject, String bearer) {
    static Learner create() {
      val subject = UUID.randomUUID().toString();
      return new Learner(subject, jwt(subject, LEARNER_ROLE));
    }
  }

  private long learnerIdOf(final Learner learner) throws Exception {
    // The first review call makes the learner row.
    assertEquals(HttpStatus.OK.value(), send("GET", SETTINGS, learner.bearer(), null).statusCode());
    return jdbc.sql(
            """
            SELECT l.id FROM video_learner l
              JOIN user_identity i ON i.user_id = l.user_id
             WHERE i.external_id = :subject
            """)
        .param("subject", learner.subject())
        .query(Long.class)
        .single();
  }

  private String insertCard(
      final long learnerId, final String type, final String key, final Instant createdAt) {
    val sentence = SENTENCE.equals(type);
    return String.valueOf(
        jdbc.sql(
                """
                INSERT INTO review_card
                       (learner_id, card_type, language, card_key, surface, meaning, search_text,
                        deck_kind, youtube_video_id, segment_start_ms, segment_end_ms, video_title,
                        spoken_in_video, state, due_at, stability, difficulty, reps, lapses,
                        learning_step, scheduled_days, created_at, updated_at, version)
                VALUES (:learnerId, :type, 'en', :key, :key, 'meaning', :key,
                        :deck, :video, :start, :end, :title,
                        :spoken, 'NEW', :createdAt, 0, 0, 0, 0, 0, 0, :createdAt, :createdAt, 0)
                RETURNING id
                """)
            .param("learnerId", learnerId)
            .param("type", type)
            .param("key", key)
            .param("deck", sentence ? "VIDEO" : "OWN")
            .param("video", sentence ? VIDEO : null)
            .param("start", sentence ? 1_000L : null)
            .param("end", sentence ? 2_000L : null)
            .param("title", sentence ? "A video" : null)
            .param("spoken", sentence ? Boolean.TRUE : null)
            .param("createdAt", Timestamp.from(createdAt))
            .query(Long.class)
            .single());
  }

  /** Moves a card inserted as new into a scheduled state, due when it was created. */
  private void schedule(final String cardId, final String state) {
    jdbc.sql("UPDATE review_card SET state = :state WHERE id = :id")
        .param("state", state)
        .param("id", Long.parseLong(cardId))
        .update();
  }

  private void bury(final Learner learner, final String... cardIds) throws Exception {
    val response =
        send(
            "POST",
            CARD_ACTIONS,
            learner.bearer(),
            Map.of("cardIds", List.of(cardIds), "action", "BURY"));
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
  }

  private JsonNode ok(final String path, final Learner learner) throws Exception {
    val response = send("GET", path, learner.bearer(), null);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return body(response);
  }

  private int logCount(final String cardId) {
    return jdbc.sql("SELECT count(*) FROM review_log WHERE card_id = :id")
        .param("id", Long.parseLong(cardId))
        .query(Integer.class)
        .single();
  }

  private long cardVersion(final String cardId) {
    return jdbc.sql("SELECT version FROM review_card WHERE id = :id")
        .param("id", Long.parseLong(cardId))
        .query(Long.class)
        .single();
  }

  private boolean isUndone(final String clientReviewId) {
    return jdbc.sql("SELECT undone_at IS NOT NULL FROM review_log WHERE client_review_id = :id")
        .param("id", clientReviewId)
        .query(Boolean.class)
        .single();
  }

  private LocalDate studyDateOf(final String clientReviewId) {
    return jdbc.sql("SELECT study_date FROM review_log WHERE client_review_id = :id")
        .param("id", clientReviewId)
        .query(LocalDate.class)
        .single();
  }

  private static Map<String, Object> answer(
      final String clientReviewId, final String cardId, final String rating, final long version) {
    val answer = new HashMap<String, Object>();
    answer.put("clientReviewId", clientReviewId);
    answer.put("cardId", cardId);
    answer.put("rating", rating);
    answer.put("expectedVersion", version);
    answer.put("durationMs", 4_000);
    return answer;
  }

  private static String undoPath(final String clientReviewId) {
    return ANSWERS + "/" + clientReviewId + "/undo";
  }

  private JsonNode queue(final Learner learner, final String query) throws Exception {
    val response = send("GET", QUEUE + query, learner.bearer(), null);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return body(response);
  }

  private JsonNode queueCard(final Learner learner, final String cardId) throws Exception {
    return queue(learner, "")
        .path("batch")
        .valueStream()
        .filter(card -> card.path("id").asString().equals(cardId))
        .findFirst()
        .orElseThrow();
  }

  private static JsonNode previewOf(final JsonNode card, final String rating) {
    return card.path("previews")
        .valueStream()
        .filter(preview -> preview.path("rating").asString().equals(rating))
        .findFirst()
        .orElseThrow();
  }

  private static List<String> typesOf(final JsonNode queue) {
    return queue.path("batch").valueStream().map(card -> card.path("cardType").asString()).toList();
  }

  private List<HttpResponse<String>> parallel(
      final int times, final Callable<HttpResponse<String>> call) throws Exception {
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int index = 0; index < times; index++) {
      calls.add(call);
    }
    return parallel(times, calls);
  }

  private static List<HttpResponse<String>> parallel(
      final int threads, final List<Callable<HttpResponse<String>>> calls) throws Exception {
    val start = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(threads)) {
      val futures = new ArrayList<Future<HttpResponse<String>>>();
      for (val call : calls) {
        futures.add(
            pool.submit(
                () -> {
                  start.await();
                  return call.call();
                }));
      }
      start.countDown();
      val responses = new ArrayList<HttpResponse<String>>();
      for (val future : futures) {
        responses.add(future.get());
      }
      return responses;
    }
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
}
