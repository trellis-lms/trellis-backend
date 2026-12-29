package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.videolesson.LessonApi;
import io.trellis.assessment.api.StudentResultHome;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class LearnerHomeTest {
  private static final String HOME = "/api/home/learner";
  private static final String SETTINGS = "/api/review/settings";
  private static final String TIME_ZONE = "/api/video-study/me/settings";
  private static final String VIDEOS = "/api/video-study/me/videos/";
  private static final String FIRST = "aaaaaaaaaaa";
  private static final String SECOND = "bbbbbbbbbbb";
  private static final String HO_CHI_MINH = "Asia/Ho_Chi_Minh";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private final StudentResultHome resultHome;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aStudentInAClass() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void workResultsAndClassesMatchTheStudentsOwnLists() throws Exception {
    // Given
    assignRound(examId, settings("To do", classId));
    assignRound(examId, window("Upcoming", 60, 900));
    handIn(assignRound(examId, settings("Handed in", classId)), student);
    val lesson = video(teacher, "Watched", classId, 500);
    video(teacher, "Unwatched", classId, 500);
    video(teacher, "Extra", classId, 400);
    assertEquals(
        200, http.request(port, "PUT", watched(lesson), student.token(), null).statusCode());

    // When
    val home = read(student, HOME);

    // Then
    val counts = api.json(api.get(student, AttemptApi.MINE + "/counts"), 200);
    val work = home.path("assignments").path("data");
    assertEquals(counts.path("toDo").asInt(), work.path("toDo").asInt());
    assertEquals(3, work.path("toDo").asInt());
    assertEquals(1, work.path("upcoming").asInt());
    assertEquals(List.of("Upcoming"), texts(work.path("upcomingItems"), "name"));
    assertEquals(1, work.path("videosDone").asInt());
    val results = home.path("results").path("data");
    assertEquals(1, results.path("handedIn").asInt());
    assertEquals(List.of("Handed in"), texts(results.path("items"), "name"));
    val classRow = home.path("classes").path("data").path("items").path(0);
    assertEquals("Class A", classRow.path("name").asString());
    assertEquals("External user", classRow.path("teacherName").asString());
    assertEquals(3, classRow.path("toDo").asInt());
  }

  @Test
  void anotherStudentSeesNothingOfItAndATeacherIsRefused() throws Exception {
    // Given
    handIn(assignRound(examId, settings("Mine", classId)), student);
    saveVideo(student, FIRST);
    insertCard(student, "harbor", "NEW");

    // When
    val home = read(api.student(), HOME);

    // Then
    assertEquals(0, home.path("assignments").path("data").path("toDo").asInt());
    assertEquals(0, home.path("results").path("data").path("handedIn").asInt());
    assertEquals(0, home.path("classes").path("data").path("total").asInt());
    assertEquals(0, home.path("review").path("data").path("due").asInt());
    assertEquals(0, home.path("videos").path("data").path("recent").size());
    assertEquals(403, api.get(teacher, HOME).statusCode());
    assertEquals(401, http.request(port, "GET", HOME, null, null).statusCode());
  }

  @Test
  void dueCardsAreWhatTheReviewQueueHoldsAndLearnedOnesAreThoseInReview() throws Exception {
    // Given
    insertCard(student, "harbor", "NEW");
    insertCard(student, "passion", "REVIEW");
    insertCard(student, "river", "REVIEW");

    // When
    val review = read(student, HOME).path("review").path("data");

    // Then
    val queue = api.json(api.get(student, "/api/review/queue"), 200).path("counts");
    assertEquals(
        queue.path("newCards").asInt()
            + queue.path("learning").asInt()
            + queue.path("reviews").asInt(),
        review.path("due").asInt());
    assertEquals(3, review.path("due").asInt());
    assertEquals(2, review.path("learned").asInt());
    assertEquals(3, review.path("next").size());
  }

  @Test
  void theStreakFollowsTheStudyDayOfTheLearnersZoneAndAMissedDayResetsIt() throws Exception {
    // Given: answers just before and just after 04:00 in the learner's zone.
    val zone = ZoneId.of(HO_CHI_MINH);
    put(student, TIME_ZONE, Map.of("timeZone", HO_CHI_MINH));
    val beforeFour = LocalDateTime.of(2026, 12, 21, 3, 59).atZone(zone).toInstant();
    clock.set(beforeFour.minusSeconds(3600));
    val first = insertCard(student, "harbor", "NEW");
    val second = insertCard(student, "passion", "NEW");
    clock.set(beforeFour);
    answer(student, first);
    clock.set(beforeFour.plusSeconds(120));
    val yesterdayOnly = streakOf(student);
    answer(student, second);

    // When
    val both = streakOf(student);
    clock.advance(Duration.ofDays(2));
    val afterAMissedDay = streakOf(student);

    // Then
    assertEquals(1, yesterdayOnly.path("days").asInt());
    assertFalse(yesterdayOnly.path("studiedToday").asBoolean());
    assertEquals(2, both.path("days").asInt());
    assertTrue(both.path("studiedToday").asBoolean());
    assertEquals(0, afterAMissedDay.path("days").asInt());
  }

  @Test
  void watchingAndAnsweringAddUpTodaysMinutesAndANewGoalCountsAtOnce() throws Exception {
    // Given: midday, so that the half hour this moves the clock stays within one study day.
    clock.set(Instant.parse("2026-12-21T12:00:00Z"));
    saveVideo(student, SECOND);
    clock.advance(Duration.ofMinutes(1));
    saveVideo(student, FIRST);
    position(student, FIRST, 1_000);

    // When: three saves of a playing video, then a pause far longer than a save interval.
    for (int save = 1; save <= 3; save++) {
      clock.advance(Duration.ofSeconds(40));
      position(student, FIRST, 1_000 + save * 40_000);
    }
    clock.advance(Duration.ofMinutes(30));
    position(student, FIRST, 500_000);
    val studied = read(student, HOME);
    val current = api.get(student, SETTINGS);
    val saved =
        http.request(
            port,
            "PUT",
            SETTINGS,
            student.token(),
            Map.of(
                "sentenceCardsAutomatic", true,
                "sentenceCardsPerDay", 5,
                "dailyGoalMinutes", 30),
            Map.of("If-Match", current.headers().firstValue("ETag").orElseThrow()));
    assertEquals(200, saved.statusCode(), saved.body());
    val after = read(student, HOME);

    // Then
    assertEquals(2, studied.path("studyTime").path("data").path("minutesToday").asInt());
    assertEquals(15, studied.path("studyTime").path("data").path("goalMinutes").asInt());
    assertEquals(30, after.path("studyTime").path("data").path("goalMinutes").asInt());
    val videos = studied.path("videos").path("data");
    assertEquals(FIRST, videos.path("continueWatching").path("videoId").asString());
    assertEquals(500_000, videos.path("continueWatching").path("resumePositionMs").asLong());
    assertEquals(List.of(SECOND), texts(videos.path("recent"), "videoId"));
  }

  @Test
  void aBlockThatBreaksItsTransactionLeavesTheOthersAnswering() throws Exception {
    // Given
    assignRound(examId, settings("To do", classId));
    doAnswer(call -> jdbc.sql("SELECT 1 / 0").query(Integer.class).single())
        .when(resultHome)
        .summaryOf(any(), anyInt());

    // When
    val home = api.json(api.get(student, HOME), 200);

    // Then
    home.properties()
        .forEach(
            block ->
                assertEquals(
                    !"results".equals(block.getKey()),
                    block.getValue().path("available").asBoolean(),
                    block.getKey()));
    assertEquals(1, home.path("assignments").path("data").path("toDo").asInt());
  }

  @Test
  void theHomeTakesAsManyStatementsForOneClassAsForMany() throws Exception {
    // Given
    assignRound(examId, settings("To do", classId));
    assignRound(examId, window("Upcoming", 600, 900));
    handIn(assignRound(examId, settings("Handed in", classId)), student);
    video(teacher, "Lesson", classId, 500);
    insertCard(student, "harbor", "NEW");
    saveVideo(student, FIRST);
    val few = statementsFor(student, HOME);

    // When
    for (int i = 0; i < 4; i++) {
      val more = api.createClass(teacher, "Class " + i);
      api.join(teacher, more, student);
      assignRound(examId, settings("More " + i, more));
      assignRound(
          examId,
          with(with(settings("Later " + i, more), "opensAt", at(600)), "closesAt", at(900)));
      handIn(assignRound(examId, settings("Done " + i, more)), student);
      video(teacher, "More lesson " + i, more, 500);
      insertCard(student, "word" + i, "REVIEW");
      saveVideo(student, "cccccccccc" + i);
    }

    // Then
    assertEquals(few, statementsFor(student, HOME));
  }

  private JsonNode streakOf(final Person who) throws Exception {
    return read(who, HOME).path("streak").path("data");
  }

  private void put(final Person who, final String path, final Object body) throws Exception {
    val response = http.request(port, "PUT", path, who.token(), body);
    assertTrue(response.statusCode() < 300, response.body());
  }

  private void saveVideo(final Person who, final String videoId) throws Exception {
    put(who, VIDEOS + videoId, Map.of("title", "Video " + videoId));
  }

  private void position(final Person who, final String videoId, final long positionMs)
      throws Exception {
    put(who, VIDEOS + videoId + "/position", Map.of("positionMs", positionMs));
  }

  private void answer(final Person who, final long cardId) throws Exception {
    val answer = new HashMap<String, Object>();
    answer.put("clientReviewId", UUID.randomUUID().toString());
    answer.put("cardId", String.valueOf(cardId));
    answer.put("rating", "GOOD");
    answer.put("expectedVersion", 0);
    answer.put("durationMs", 4_000);
    api.json(api.post(who, "/api/review/answers", answer), 200);
  }

  /** Cards come from saved sentences and words; here they are test data only. */
  private long insertCard(final Person who, final String word, final String state)
      throws Exception {
    // The first review call makes the learner row.
    api.json(api.get(who, SETTINGS), 200);
    return jdbc.sql(
            """
            INSERT INTO review_card
                   (learner_id, card_type, language, card_key, surface, meaning, search_text,
                    deck_kind, state, due_at, stability, difficulty, reps, lapses, learning_step,
                    scheduled_days, last_reviewed_at, created_at, updated_at, version)
            SELECT l.id, 'WORD', 'en', :word, :word, 'meaning', :word, 'OWN', :state, :now, :memory,
                   :memory, 0, 0, 0, 0, :reviewedAt, :now, :now, 0
              FROM video_learner l WHERE l.user_id = :userId
            RETURNING id
            """)
        .param("word", word)
        .param("state", state)
        .param("memory", "NEW".equals(state) ? 0 : 5)
        .param(
            "reviewedAt",
            "NEW".equals(state) ? null : Timestamp.from(clock.instant()),
            java.sql.Types.TIMESTAMP)
        .param("now", Timestamp.from(clock.instant()))
        .param("userId", who.id())
        .query(Long.class)
        .single();
  }

  private static String watched(final String assignmentId) {
    return "/api/me/video-assignments/" + assignmentId + "/sentences/0/watched";
  }

  private String video(final Person owner, final String title, final Object... classDue)
      throws Exception {
    val content = LessonApi.content(title);
    val lesson = api.json(api.post(owner, "/api/video-lessons", content), 201);
    val id = lesson.path("id").asString();
    api.json(api.command(owner, "/api/video-lessons/" + id + "/revisions", 1, content), 201);
    String last = null;
    for (int i = 0; i < classDue.length; i += 2) {
      val terms =
          Map.of(
              "classIds",
              List.of(classDue[i]),
              "opensAt",
              at(-10),
              "dueAt",
              at((Integer) classDue[i + 1]),
              "steps",
              List.of("WATCH"));
      last =
          api.json(api.post(owner, "/api/video-lessons/" + id + "/assignments", terms), 201)
              .path("id")
              .asString();
    }
    return last;
  }

  private Map<String, Object> window(final String name, final int opens, final int closes) {
    return with(with(settings(name, classId), "opensAt", at(opens)), "closesAt", at(closes));
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private JsonNode assignRound(final String examId, final Map<String, Object> settings)
      throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private void handIn(final JsonNode round, final Person who) throws Exception {
    val paper = attempts.started(who, round);
    api.json(attempts.handIn(who, paper, List.of()), 200);
  }

  private long statementsFor(final Person person, final String path) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(person, path);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }

  /** The home with every block answered. */
  private JsonNode read(final Person person, final String path) throws Exception {
    val home = api.json(api.get(person, path), 200);
    home.forEach(block -> assertTrue(block.path("available").asBoolean(), home.toString()));
    return home;
  }

  private static List<String> texts(final JsonNode items, final String field) {
    return items.valueStream().map(item -> item.path(field).asString()).toList();
  }
}
