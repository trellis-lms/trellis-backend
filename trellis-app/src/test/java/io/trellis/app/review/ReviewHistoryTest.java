package io.trellis.app.review;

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
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The streak, the home's figures, the calendar and its day lists. */
@SecurityTestContext
@RequiredArgsConstructor
class ReviewHistoryTest {
  private static final String PROGRESS = "/api/review/progress";
  private static final String DAYS = "/api/review/days";
  private static final String FORECAST = "/api/review/forecast";
  private static final String ANSWERS = "/api/review/answers";
  private static final String CARD_ACTIONS = "/api/review/cards/actions";
  private static final String QUEUE = "/api/review/queue";
  private static final String DECKS = "/api/review/decks";
  private static final String TOPICS = "/api/review/topics";
  private static final String PRACTICE = "/api/video-practice/answers";
  private static final String ME_SETTINGS = "/api/video-study/me/settings";
  private static final String SETTINGS = "/api/review/settings";
  private static final String LEARNER_ROLE = "learner";
  private static final String HO_CHI_MINH = "Asia/Ho_Chi_Minh";
  private static final String BERLIN = "Europe/Berlin";
  private static final String LOS_ANGELES = "America/Los_Angeles";
  private static final String NEW = "NEW";
  private static final String REVIEW = "REVIEW";
  private static final String LEARNING = "LEARNING";
  private static final String GOOD = "GOOD";
  private static final String AGAIN = "AGAIN";
  private static final String DICTATION = "DICTATION";
  private static final String LINE = "A sentence to practise";
  private static final LocalDate TODAY = LocalDate.of(2027, 1, 15);

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final JsonMapper json;
  private final MutableClock clock;
  // Cards in a given state and answers of past days have no API; this is test data only.
  private final JdbcClient jdbc;

  private final String video = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  private String transcriptId;

  @Test
  void answersAt0359And0401AreTwoStudyDays() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);

    // When
    at(HO_CHI_MINH, TODAY.atTime(3, 59));
    practise(learner, DICTATION);
    at(HO_CHI_MINH, TODAY.atTime(4, 1));
    practise(learner, DICTATION);

    // Then
    assertEquals(2, progress(learner).path("streak").asInt());
    assertEquals(
        List.of(TODAY.minusDays(1).toString(), TODAY.toString()), practiceDays(learner.id()));
  }

  @Test
  void aMissedDayGivesNoStreakAndTheNextAnswerStartsAtOne() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.minusDays(2).atTime(12, 0));
    practise(learner, DICTATION);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));

    // When
    val before = progress(learner);
    practise(learner, DICTATION);
    val after = progress(learner);

    // Then
    assertEquals(0, before.path("streak").asInt());
    assertFalse(before.path("studiedToday").asBoolean());
    assertEquals(1, after.path("streak").asInt());
    assertTrue(after.path("studiedToday").asBoolean());
  }

  @Test
  void aFillInExerciseCountsForTheStreakAndYesterdayStillCountsToday() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.minusDays(1).atTime(12, 0));
    practise(learner, "FILL_BLANK");

    // When
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val progress = progress(learner);

    // Then
    assertEquals(1, progress.path("streak").asInt());
    assertFalse(progress.path("studiedToday").asBoolean());
  }

  @Test
  void undoingTheDaysOnlyAnswerDropsTheDay() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val cardId = insertCard(learner.id(), "harbor", NEW, clock.instant(), null);
    val clientReviewId = answerCard(learner, cardId, GOOD);
    val before = progress(learner);

    // When
    val undo = send("POST", ANSWERS + "/" + clientReviewId + "/undo", learner.bearer(), null);
    val after = progress(learner);

    // Then
    assertEquals(HttpStatus.OK.value(), undo.statusCode(), undo.body());
    assertEquals(1, before.path("streak").asInt());
    assertEquals(0, after.path("streak").asInt());
    assertFalse(after.path("studiedToday").asBoolean());
    assertEquals(0, dayOf(month(learner, "2027-01"), TODAY).path("answers").asInt());
    assertTrue(answersOn(learner, TODAY, "").path("items").isEmpty());
  }

  @Test
  void aResentAnswerChangesNeitherTheStreakNorTheCounts() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val headers = Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, UUID.randomUUID().toString());
    val cardId = insertCard(learner.id(), "harbor", NEW, clock.instant(), null);
    val review = reviewAnswer(UUID.randomUUID().toString(), cardId, GOOD);

    // When
    for (int sent = 0; sent < 2; sent++) {
      val practice =
          http.request(
              port, "POST", PRACTICE, learner.bearer(), practiceAnswer(DICTATION), headers);
      assertEquals(HttpStatus.CREATED.value(), practice.statusCode(), practice.body());
      send("POST", ANSWERS, learner.bearer(), review);
    }

    // Then
    assertEquals(1, progress(learner).path("streak").asInt());
    assertEquals(List.of(TODAY.toString()), practiceDays(learner.id()));
    assertEquals(1, answersOn(learner, TODAY, "").path("items").size());
  }

  @Test
  void anAnswerAt0100IsOnThePreviousDay() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(1, 0));
    val cardId = insertCard(learner.id(), "harbor", NEW, clock.instant(), null);

    // When
    answerCard(learner, cardId, GOOD);
    val month = month(learner, "2027-01");

    // Then
    assertEquals(1, dayOf(month, TODAY.minusDays(1)).path("answers").asInt());
    assertEquals(0, dayOf(month, TODAY).path("answers").asInt());
    assertEquals(1, answersOn(learner, TODAY.minusDays(1), "").path("items").size());
    assertTrue(answersOn(learner, TODAY, "").path("items").isEmpty());
  }

  @Test
  void theMonthCountsAnswersRatingsMinutesAndFromTodayOnTheDueCards() throws Exception {
    // Given: the mock's rules: minutes to the nearest, today holds the overdue, a bury moves a
    // card.
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val past = TODAY.minusDays(5);
    insertLog(learner.id(), past, GOOD, NEW, 40_000, false);
    insertLog(learner.id(), past, AGAIN, REVIEW, 30_000, false);
    insertLog(learner.id(), past, GOOD, REVIEW, 90_000, true);
    insertDue(learner.id(), "overdue", TODAY.minusDays(3));
    insertDue(learner.id(), "today", TODAY);
    insertDue(learner.id(), "later", TODAY.plusDays(5));
    insertDue(learner.id(), "next month", TODAY.plusDays(20));
    val buried = insertDue(learner.id(), "buried", TODAY.plusDays(1));
    update(buried, "buried_until", instant(HO_CHI_MINH, TODAY.plusDays(7).atTime(12, 0)));
    val suspended = insertDue(learner.id(), "suspended", TODAY.plusDays(5));
    update(suspended, "suspended_at", clock.instant());
    insertCard(learner.id(), "fresh", NEW, clock.instant(), null);

    // When
    val month = month(learner, "2027-01");
    val forecast = body(send("GET", FORECAST + "?days=17", learner.bearer(), null));

    // Then
    assertEquals(31, month.size());
    val answered = dayOf(month, past);
    assertEquals(
        "2 1 0 1 0 1 null",
        String.join(
            " ",
            answered.path("answers").asString(),
            answered.path("ratings").path("again").asString(),
            answered.path("ratings").path("hard").asString(),
            answered.path("ratings").path("good").asString(),
            answered.path("ratings").path("easy").asString(),
            answered.path("minutes").asString(),
            answered.path("due").isNull() ? "null" : answered.path("due").asString()));
    val due = new HashMap<String, Integer>();
    for (val day : month) {
      if (day.path("due").asInt(0) > 0) {
        due.put(day.path("day").asString(), day.path("due").asInt());
      }
    }
    assertEquals(Map.of("2027-01-15", 2, "2027-01-20", 1, "2027-01-22", 1), Map.copyOf(due));
    for (val day : forecast) {
      val date = LocalDate.parse(day.path("day").asString());
      assertEquals(day.path("count").asInt(), dayOf(month, date).path("due").asInt(), "" + date);
      assertEquals(day.path("count").asInt(), dueOn(learner, date, "").path("items").size());
    }
  }

  @Test
  void aBuriedReviewOrLearningCardLeavesTodayEverywhereAndIsDueTomorrow() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val review = insertDue(learner.id(), "review", TODAY);
    val learning = insertCard(learner.id(), "learning", LEARNING, clock.instant(), null);
    jdbc.sql("UPDATE review_card SET topic = 'TRAVEL' WHERE learner_id = :learnerId")
        .param("learnerId", learner.id())
        .update();
    val before = ok(QUEUE, learner).path("counts");
    val deckBefore = ok(DECKS, learner).get(0).path("due").asInt();
    val topicBefore = ok(TOPICS, learner).path("topics").get(0).path("today").asInt();
    val minutesBefore = progress(learner).path("minutesToday").asInt();

    // When
    bury(learner, review, learning);
    val queue = ok(QUEUE, learner);

    // Then
    assertEquals(1, before.path("reviews").asInt());
    assertEquals(1, before.path("learning").asInt());
    assertEquals(2, deckBefore);
    assertEquals(2, topicBefore);
    assertEquals(1, minutesBefore);
    assertTrue(queue.path("batch").isEmpty());
    assertEquals(0, queue.path("counts").path("reviews").asInt());
    assertEquals(0, queue.path("counts").path("learning").asInt());
    assertEquals(0, ok(DECKS, learner).get(0).path("due").asInt());
    assertEquals(0, ok(TOPICS, learner).path("topics").get(0).path("today").asInt());
    assertEquals(0, progress(learner).path("minutesToday").asInt());
    assertTrue(dueOn(learner, TODAY, "").path("items").isEmpty());
    assertEquals(
        List.of("review", "learning"), textsOf(dueOn(learner, TODAY.plusDays(1), ""), "surface"));
    val month = month(learner, "2027-01");
    assertEquals(0, dayOf(month, TODAY).path("due").asInt());
    assertEquals(2, dayOf(month, TODAY.plusDays(1)).path("due").asInt());
    val forecast = ok(FORECAST + "?days=2", learner);
    assertEquals(0, forecast.get(0).path("count").asInt());
    assertEquals(2, forecast.get(1).path("count").asInt());
  }

  @Test
  void aLearningCardBuriedShortlyBefore4amIsNotAskedAheadOfTheNewDay() throws Exception {
    // Given: the next study day starts inside the learn-ahead window.
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(3, 55));
    val learning = insertCard(learner.id(), "learning", LEARNING, clock.instant(), null);
    bury(learner, learning);

    // When
    val buried = ok(QUEUE, learner);
    at(HO_CHI_MINH, TODAY.atTime(4, 0));
    val back = ok(QUEUE, learner);

    // Then
    assertTrue(buried.path("batch").isEmpty());
    assertEquals(1, back.path("counts").path("learning").asInt());
  }

  @Test
  void theDueListPagesTodaysCardsOverdueFirstAndAPastDayHasNone() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    insertDue(learner.id(), "today", TODAY);
    insertDue(learner.id(), "overdue", TODAY.minusDays(3));

    // When
    val first = dueOn(learner, TODAY, "?first=1");
    val second = dueOn(learner, TODAY, "?first=1&after=" + cursorOf(first));
    val past = dueOn(learner, TODAY.minusDays(3), "");

    // Then
    assertEquals(List.of("overdue"), textsOf(first, "surface"));
    assertEquals(List.of("today"), textsOf(second, "surface"));
    assertFalse(second.path("hasNext").asBoolean());
    assertTrue(past.path("items").isEmpty());
  }

  @Test
  void aDaysAnswersArePagedNewestFirst() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val ids = new ArrayList<String>();
    for (int index = 0; index < 3; index++) {
      clock.set(instant(HO_CHI_MINH, TODAY.atTime(12, index)));
      val cardId = insertCard(learner.id(), "word " + index, NEW, clock.instant(), null);
      ids.add(answerCard(learner, cardId, GOOD));
    }

    // When
    val first = answersOn(learner, TODAY, "?first=2");
    val second = answersOn(learner, TODAY, "?first=2&after=" + cursorOf(first));

    // Then
    assertEquals(List.of(ids.get(2), ids.get(1)), textsOf(first, "clientReviewId"));
    assertEquals(List.of(ids.get(0)), textsOf(second, "clientReviewId"));
    assertFalse(second.path("hasNext").asBoolean());
  }

  @Test
  void aDeletedCardsAnswerStaysListedWithoutAnId() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    val cardId = insertCard(learner.id(), "harbor", NEW, clock.instant(), null);
    answerCard(learner, cardId, GOOD);
    val kept = answersOn(learner, TODAY, "").path("items").get(0);

    // When
    send(
        "POST",
        CARD_ACTIONS,
        learner.bearer(),
        Map.of("cardIds", List.of(cardId), "action", "DELETE"));
    val deleted = answersOn(learner, TODAY, "").path("items").get(0);

    // Then
    assertEquals(cardId, kept.path("cardId").asString());
    assertTrue(deleted.path("cardId").isNull());
    assertEquals("harbor", deleted.path("word").asString());
    assertEquals(1, progress(learner).path("streak").asInt());
  }

  @Test
  void anotherLearnerSeesNothingOfIt() throws Exception {
    // Given
    val owner = learnerIn(HO_CHI_MINH);
    val other = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    insertLog(owner.id(), TODAY, GOOD, REVIEW, 5_000, false);
    insertDue(owner.id(), "harbor", TODAY);
    practise(owner, DICTATION);

    // When
    val progress = progress(other);
    val today = dayOf(month(other, "2027-01"), TODAY);

    // Then
    assertEquals(0, progress.path("streak").asInt());
    assertTrue(progress.path("retention").isNull());
    assertEquals(0, progress.path("minutesToday").asInt());
    assertEquals(0, today.path("answers").asInt());
    assertEquals(0, today.path("due").asInt());
    assertTrue(answersOn(other, TODAY, "").path("items").isEmpty());
    assertTrue(dueOn(other, TODAY, "").path("items").isEmpty());
  }

  @Test
  void anOffsetIsRefusedAsATimeZoneAndARegionNameIsNot() throws Exception {
    // Given
    val learner = learnerIn(BERLIN);

    // When
    val offset = send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", "+07:00"));
    val region = send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", HO_CHI_MINH));

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), offset.statusCode(), offset.body());
    assertEquals(HttpStatus.OK.value(), region.statusCode(), region.body());
  }

  @Test
  void aStoredOffsetZoneIsReadAsUtcAndTheRowIsKept() throws Exception {
    // Given: a row saved before offsets were refused.
    val learner = learnerIn(BERLIN);
    jdbc.sql("UPDATE video_learner SET time_zone = '+07:00' WHERE id = :id")
        .param("id", learner.id())
        .update();

    // When
    val response = send("GET", "/api/video-study/me", learner.bearer(), null);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("UTC", json.readTree(response.body()).path("timeZone").asString());
    assertEquals(
        "+07:00",
        jdbc.sql("SELECT time_zone FROM video_learner WHERE id = :id")
            .param("id", learner.id())
            .query(String.class)
            .single());
  }

  @Test
  void aTimeZoneChangeLeavesPastDaysAlone() throws Exception {
    // Given: 06:00 in Ho Chi Minh City is still the day before in Los Angeles.
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(6, 0));
    val cardId = insertCard(learner.id(), "harbor", NEW, clock.instant(), null);
    answerCard(learner, cardId, GOOD);
    practise(learner, DICTATION);

    // When
    send("PUT", ME_SETTINGS, learner.bearer(), Map.of("timeZone", LOS_ANGELES));
    at(LOS_ANGELES, TODAY.atTime(12, 0));

    // Then
    assertEquals(List.of(TODAY.toString()), practiceDays(learner.id()));
    assertEquals(1, dayOf(month(learner, "2027-01"), TODAY).path("answers").asInt());
    assertEquals(1, answersOn(learner, TODAY, "").path("items").size());
    assertEquals(1, progress(learner).path("streak").asInt());
  }

  @Test
  void theDayStillStartsAt0400WhenTheClocksGoForward() throws Exception {
    // Given: in Berlin the clocks skip from 02:00 to 03:00 on 28 March 2027.
    val learner = learnerIn(BERLIN);
    val eve = LocalDate.of(2027, 3, 27);
    val morning = eve.plusDays(1);
    at(BERLIN, eve.atTime(12, 0));
    val before = insertCard(learner.id(), "before", REVIEW, clock.instant(), null);
    update(before, "due_at", instant(BERLIN, morning.atTime(3, 59)));
    val after = insertCard(learner.id(), "after", REVIEW, clock.instant(), null);
    update(after, "due_at", instant(BERLIN, morning.atTime(4, 0)));

    // When
    val month = month(learner, "2027-03");
    val eveList = dueOn(learner, eve, "");
    val morningList = dueOn(learner, morning, "");
    at(BERLIN, morning.atTime(3, 59));
    practise(learner, DICTATION);
    at(BERLIN, morning.atTime(4, 0));
    practise(learner, DICTATION);

    // Then
    assertEquals(1, dayOf(month, eve).path("due").asInt());
    assertEquals(1, dayOf(month, morning).path("due").asInt());
    assertEquals(List.of("before"), textsOf(eveList, "surface"));
    assertEquals(List.of("after"), textsOf(morningList, "surface"));
    assertEquals(List.of(eve.toString(), morning.toString()), practiceDays(learner.id()));
    assertEquals(2, progress(learner).path("streak").asInt());
  }

  @Test
  void retentionReadsReviewCardsOfTheLastThirtyStudyDays() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    insertLog(learner.id(), TODAY, GOOD, REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY, "EASY", REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY, AGAIN, REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY, "HARD", REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY.minusDays(29), GOOD, REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY.minusDays(30), AGAIN, REVIEW, 1_000, false);
    insertLog(learner.id(), TODAY, AGAIN, NEW, 1_000, false);
    insertLog(learner.id(), TODAY, AGAIN, LEARNING, 1_000, false);
    insertLog(learner.id(), TODAY, AGAIN, REVIEW, 1_000, true);

    // When
    val progress = progress(learner);

    // Then
    assertEquals(0.6, progress.path("retention").asDouble(), 0.000_1);
  }

  @Test
  void todaysMinutesAreTheQueueTimesTheMedianAnswer() throws Exception {
    // Given: seven new cards and no history, then a history whose median is one minute.
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    for (int index = 0; index < 7; index++) {
      insertCard(learner.id(), "word " + index, NEW, clock.instant(), null);
    }
    val withoutHistory = progress(learner);

    // When
    insertLog(learner.id(), TODAY.minusDays(1), GOOD, NEW, 30_000, false);
    insertLog(learner.id(), TODAY.minusDays(1), GOOD, NEW, 90_000, false);
    val withHistory = progress(learner);

    // Then
    assertEquals(2, withoutHistory.path("minutesToday").asInt());
    assertEquals(7, withHistory.path("minutesToday").asInt());
  }

  @Test
  void theMedianReadsOnlyTheNewestTwoHundredAnswers() throws Exception {
    // Given: six-second answers lately, five-minute ones before them.
    val learner = learnerIn(HO_CHI_MINH);
    at(HO_CHI_MINH, TODAY.atTime(12, 0));
    for (int index = 0; index < 10; index++) {
      insertCard(learner.id(), "word " + index, NEW, clock.instant(), null);
    }
    insertLogs(learner.id(), TODAY.minusDays(1), 200, 6_000);
    insertLogs(learner.id(), TODAY.minusDays(9), 300, 300_000);

    // When
    val progress = progress(learner);

    // Then
    assertEquals(1, progress.path("minutesToday").asInt());
  }

  @Test
  void aMalformedMonthOrDateIsRefused() throws Exception {
    // Given
    val learner = learnerIn(HO_CHI_MINH);
    val paths =
        List.of(
            DAYS,
            DAYS + "?month=2027-13",
            DAYS + "?month=0000-01",
            DAYS + "?month=+12027-01",
            DAYS + "/2027-02-30/answers",
            DAYS + "/today/due");

    // When
    val statuses = new ArrayList<Integer>();
    for (val path : paths) {
      statuses.add(send("GET", path, learner.bearer(), null).statusCode());
    }

    // Then
    assertEquals(paths.stream().map(path -> HttpStatus.BAD_REQUEST.value()).toList(), statuses);
  }

  private record Learner(long id, String bearer) {}

  private Learner learnerIn(final String zone) throws Exception {
    val subject = UUID.randomUUID().toString();
    val bearer = jwt(subject, LEARNER_ROLE);
    // The first call makes the learner row.
    val response = send("PUT", ME_SETTINGS, bearer, Map.of("timeZone", zone));
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(HttpStatus.OK.value(), send("GET", SETTINGS, bearer, null).statusCode());
    val id =
        jdbc.sql(
                """
                SELECT l.id FROM video_learner l
                  JOIN user_identity i ON i.user_id = l.user_id
                 WHERE i.external_id = :subject
                """)
            .param("subject", subject)
            .query(Long.class)
            .single();
    return new Learner(id, bearer);
  }

  private static Instant instant(final String zone, final LocalDateTime local) {
    return local.atZone(ZoneId.of(zone)).toInstant();
  }

  private void at(final String zone, final LocalDateTime local) {
    clock.set(instant(zone, local));
  }

  private String transcript() throws Exception {
    if (transcriptId == null) {
      transcriptId =
          ReadyTranscripts.create(http, port, video, new ReadyTranscripts.Line(1_000, 2_500, LINE));
    }
    return transcriptId;
  }

  private void practise(final Learner learner, final String kind) throws Exception {
    val response = send("POST", PRACTICE, learner.bearer(), practiceAnswer(kind));
    assertEquals(HttpStatus.CREATED.value(), response.statusCode(), response.body());
  }

  private Map<String, Object> practiceAnswer(final String kind) throws Exception {
    val answer = new HashMap<String, Object>();
    answer.put("videoId", video);
    answer.put("language", "en");
    answer.put("kind", kind);
    answer.put("segmentStartMs", 1_000);
    answer.put("segmentEndMs", 2_500);
    answer.put("transcriptId", transcript());
    if (kind.equals(DICTATION)) {
      answer.put("typed", LINE);
    } else {
      answer.put("blanks", List.of(Map.of("start", 2, "end", 10, "typed", "sentence")));
    }
    return answer;
  }

  private String answerCard(final Learner learner, final String cardId, final String rating)
      throws Exception {
    val clientReviewId = UUID.randomUUID().toString();
    val response =
        send("POST", ANSWERS, learner.bearer(), reviewAnswer(clientReviewId, cardId, rating));
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return clientReviewId;
  }

  private static Map<String, Object> reviewAnswer(
      final String clientReviewId, final String cardId, final String rating) {
    return Map.of(
        "clientReviewId",
        clientReviewId,
        "cardId",
        cardId,
        "rating",
        rating,
        "expectedVersion",
        0,
        "durationMs",
        4_000);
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

  private String insertDue(final long learnerId, final String key, final LocalDate day) {
    return insertCard(
        learnerId, key, REVIEW, clock.instant(), instant(HO_CHI_MINH, day.atTime(12, 0)));
  }

  private String insertCard(
      final long learnerId,
      final String key,
      final String state,
      final Instant createdAt,
      final Instant dueAt) {
    return String.valueOf(
        jdbc.sql(
                """
                INSERT INTO review_card
                       (learner_id, card_type, language, card_key, surface, meaning, search_text,
                        deck_kind, state, due_at, stability, difficulty, reps, lapses,
                        learning_step, scheduled_days, created_at, updated_at, version)
                VALUES (:learnerId, 'WORD', 'en', :key, :key, 'meaning', :key,
                        'OWN', :state, :dueAt, 5, 5, 0, 0,
                        0, 0, :createdAt, :createdAt, 0)
                RETURNING id
                """)
            .param("learnerId", learnerId)
            .param("key", key)
            .param("state", state)
            .param("dueAt", Timestamp.from(dueAt == null ? createdAt : dueAt))
            .param("createdAt", Timestamp.from(createdAt))
            .query(Long.class)
            .single());
  }

  private void update(final String cardId, final String column, final Instant value) {
    jdbc.sql("UPDATE review_card SET " + column + " = :value WHERE id = :id")
        .param("value", Timestamp.from(value))
        .param("id", Long.parseLong(cardId))
        .update();
  }

  private void insertLog(
      final long learnerId,
      final LocalDate day,
      final String rating,
      final String stateBefore,
      final int durationMs,
      final boolean undone) {
    jdbc.sql(
            """
            INSERT INTO review_log
                   (learner_id, card_id, client_review_id, card_type, word, rating, state_before,
                    state_after, reviewed_at, study_date, elapsed_days, scheduled_days, due_after,
                    duration_ms, algorithm_version, schedule_before, version_after, undone_at)
            VALUES (:learnerId, 0, :clientReviewId, 'WORD', 'word', :rating, :stateBefore,
                    'REVIEW', :at, :day, 0, 1, :at, :durationMs, 'test', '{}', 1,
                    CASE WHEN :undone THEN CAST(:at AS timestamptz) END)
            """)
        .param("learnerId", learnerId)
        .param("clientReviewId", UUID.randomUUID().toString())
        .param("rating", rating)
        .param("stateBefore", stateBefore)
        .param("at", Timestamp.from(instant(HO_CHI_MINH, day.atTime(12, 0))))
        .param("day", day)
        .param("durationMs", durationMs)
        .param("undone", undone)
        .update();
  }

  private void insertLogs(
      final long learnerId, final LocalDate day, final int count, final int durationMs) {
    for (int index = 0; index < count; index++) {
      insertLog(learnerId, day, GOOD, REVIEW, durationMs, false);
    }
  }

  private List<String> practiceDays(final long learnerId) {
    return jdbc
        .sql(
            """
            SELECT DISTINCT study_date FROM video_practice_answer
             WHERE learner_id = :learnerId ORDER BY study_date
            """)
        .param("learnerId", learnerId)
        .query(LocalDate.class)
        .list()
        .stream()
        .map(LocalDate::toString)
        .toList();
  }

  private JsonNode progress(final Learner learner) throws Exception {
    return ok(PROGRESS, learner);
  }

  private JsonNode month(final Learner learner, final String month) throws Exception {
    return ok(DAYS + "?month=" + month, learner);
  }

  private static JsonNode dayOf(final JsonNode month, final LocalDate day) {
    return month
        .valueStream()
        .filter(item -> item.path("day").asString().equals(day.toString()))
        .findFirst()
        .orElseThrow();
  }

  private JsonNode answersOn(final Learner learner, final LocalDate day, final String query)
      throws Exception {
    return ok(DAYS + "/" + day + "/answers" + query, learner);
  }

  private JsonNode dueOn(final Learner learner, final LocalDate day, final String query)
      throws Exception {
    return ok(DAYS + "/" + day + "/due" + query, learner);
  }

  private static String cursorOf(final JsonNode page) {
    return page.path("nextCursor").asString().replace("=", "%3D");
  }

  private static List<String> textsOf(final JsonNode page, final String field) {
    return page.path("items").valueStream().map(item -> item.path(field).asString()).toList();
  }

  private JsonNode ok(final String path, final Learner learner) throws Exception {
    val response = send("GET", path, learner.bearer(), null);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return body(response);
  }

  private HttpResponse<String> send(
      final String method, final String path, final String bearer, final Object body)
      throws Exception {
    return http.request(port, method, path, bearer, body);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }
}
