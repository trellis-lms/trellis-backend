package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.cue;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Students working through an assigned lesson against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentWorkTest {
  private static final String MINE = "/api/me/video-assignments/";
  private static final List<String> KEY_SENTENCES =
      List.of(
          "one two three four five six seven eight nine ten",
          "red orange yellow green blue indigo violet black white grey");
  private static final String GOOD = "GOOD";
  private static final String HARD = "HARD";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final DataSource dataSource;
  private final JsonMapper json;
  private final VideoAssignmentWorkRepository workRepository;
  private LessonApi api;
  private LessonApi.Person teacher;
  private String group;

  @BeforeEach
  void createDriver() throws Exception {
    api = new LessonApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
    group = api.createClass(teacher, "Group");
  }

  @Test
  void workIsThereAgainAfterAReloadAndTheLessonCompletesOnce() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "WATCH", "SHADOW", "DICTATION");

    // When
    watch(student, id, 0, 200);
    watch(student, id, 1, 200);
    rate(student, id, 0, HARD);
    rate(student, id, 1, GOOD);
    dictate(student, id, 0, 80);
    val halfway = mine(student, id).path("progress");
    dictate(student, id, 0, 40);
    val done = dictate(student, id, 1, 30).path("progress");
    clock.set(clock.instant().plus(Duration.ofHours(1)));
    rate(student, id, 0, GOOD);

    // Then
    assertTrue(halfway.path("completedAt").isNull(), halfway.toString());
    assertFalse(done.path("completedAt").isNull(), done.toString());
    assertFalse(done.path("late").asBoolean());
    val after = mine(student, id).path("progress");
    assertEquals(done.path("completedAt").asString(), after.path("completedAt").asString());
    assertEquals(done.path("finishedAt").asString(), after.path("completedAt").asString());
    val first = after.path("sentences").get(0);
    assertTrue(first.path("watched").asBoolean());
    assertEquals(GOOD, first.path("selfRating").asString());
    assertEquals(2, first.path("shadowTries").asInt());
    assertEquals(80, first.path("dictationBest").asInt());
    assertEquals(2, first.path("dictationTries").asInt());
    val row = students(id).get(0);
    assertEquals("COMPLETED", row.path("status").asString());
    assertEquals(3, row.path("stepsDone").asInt());
  }

  @Test
  void aLessonDictationIsGradedByTheServerNotByWhatTheBrowserClaims() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "DICTATION");
    val forged = dictation(0, key(), 30);
    forged.put("score", 100);

    // When
    val answered = api.json(post(student, id, 0, forged), 200);

    // Then
    assertEquals(30, answered.path("grading").path("score").asInt());
    assertEquals("MISSED", answered.path("grading").path("outcome").asString());
    assertEquals(
        30, answered.path("progress").path("sentences").get(0).path("dictationBest").asInt());
  }

  @Test
  void aLessonNotYetOpenShowsItsPlanAndTakesNoWrite() throws Exception {
    // Given
    val student = student();
    val id = assignedFrom(in(1), in(2), "WATCH", "DICTATION");

    // When
    val before = mine(student, id);
    val watched = put(student, id, 0);
    val answered = post(student, id, 0, dictation(0, key(), 100));

    // Then
    assertFalse(before.path("open").asBoolean());
    assertTrue(before.path("content").isNull());
    assertEquals(2, before.path("keySentenceCount").asInt());
    assertEquals("hello", before.path("words").get(0).path("word").asString());
    assertCode(watched, 409, "VIDEO_ASSIGNMENT_NOT_OPEN");
    assertCode(answered, 409, "VIDEO_ASSIGNMENT_NOT_OPEN");
    clock.set(in(1));
    assertFalse(mine(student, id).path("content").isNull());
  }

  @Test
  void onlyKeySentencesAndAssignedStepsAreTaken() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "DICTATION");
    val noTyped = dictation(0, key(), 50);
    noTyped.remove("typed");
    val noId = dictation(0, "", 50);
    val blankTyped = dictation(0, key(), 0);

    // Then
    assertCode(put(student, id, 0), 409, "VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED");
    assertCode(
        post(student, id, 0, rating(key(), GOOD)), 409, "VIDEO_ASSIGNMENT_STEP_NOT_ASSIGNED");
    assertCode(
        post(student, id, 2, dictation(0, key(), 50)), 404, "VIDEO_ASSIGNMENT_SENTENCE_NOT_FOUND");
    assertEquals(400, post(student, id, 0, noTyped).statusCode());
    assertEquals(400, post(student, id, 0, noId).statusCode());
    assertEquals(400, post(student, id, 0, blankTyped).statusCode());
    assertEquals(0, answers(student));
  }

  @Test
  void onlyAssignedStudentsReachTheLesson() throws Exception {
    // Given
    val student = student();
    val removed = student();
    val due = in(1);
    val id = assigned(due, "WATCH");
    watch(removed, id, 0, 200);
    val lateJoiner = student();
    api.remove(teacher, group, removed);
    clock.set(due.plusSeconds(1));
    val afterDue = student();
    val outsider = api.person(LEARNER_ROLE);

    // Then
    assertEquals(200, api.get(student, MINE + id).statusCode());
    assertEquals(200, api.get(lateJoiner, MINE + id).statusCode());
    for (val person : List.of(removed, afterDue, outsider, teacher)) {
      assertCode(api.get(person, MINE + id), 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    }
    assertCode(put(removed, id, 0), 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertCode(api.get(student, MINE + "nope"), 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertEquals(1, rows("video_assignment_sentence", id), "nothing of theirs is deleted");
    val former = api.get(teacher, studentPath(id, removed));
    assertTrue(api.json(former, 200).path("student").path("formerMember").asBoolean());
    assertCode(
        api.get(teacher, studentPath(id, outsider)), 404, "VIDEO_ASSIGNMENT_STUDENT_NOT_FOUND");
  }

  @Test
  void aStudentOfArchivedClassesReadsButDoesNotWrite() throws Exception {
    // Given
    val student = student();
    val due = in(1);
    val id = assigned(due, "WATCH");
    clock.set(due.plusSeconds(1));
    api.json(api.archive(teacher, group), 200);

    // Then
    assertEquals(200, api.get(student, MINE + id).statusCode());
    assertCode(put(student, id, 0), 409, "VIDEO_ASSIGNMENT_CLASS_ARCHIVED");
  }

  @Test
  void theDueInstantIsOnTimeAndOneMicrosecondLaterIsLate() throws Exception {
    // Given
    val onTime = student();
    val late = student();
    val due = in(1);
    val id = assigned(due, "WATCH");
    watch(onTime, id, 0, 200);
    watch(late, id, 0, 200);

    // When
    clock.set(due);
    val atDue = watch(onTime, id, 1, 200);
    clock.set(due.plus(1, ChronoUnit.MICROS));
    val after = watch(late, id, 1, 200);

    // Then
    assertFalse(atDue.path("late").asBoolean(), atDue.toString());
    assertTrue(after.path("late").asBoolean(), after.toString());
  }

  @Test
  void theSameAnswerSentManyTimesAtOnceCountsOneTry() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "DICTATION");
    val answer = dictation(0, key(), 70);
    val calls = new ArrayList<Callable<Integer>>();
    for (int i = 0; i < 5; i++) {
      calls.add(() -> post(student, id, 0, answer).statusCode());
    }

    // When
    val statuses = together(calls);

    // Then
    assertEquals(List.of(200, 200, 200, 200, 200), statuses);
    assertEquals(
        1,
        mine(student, id).path("progress").path("sentences").get(0).path("dictationTries").asInt());
    assertEquals(1, answers(student));
  }

  @Test
  void anAnswerIdStillBeingStoredForAnotherAssignmentIsNotCountedAgain() throws Exception {
    // Given: the first answer makes the learner, then another transaction holds an id uncommitted.
    val student = student();
    val id = assigned(in(2), "DICTATION");
    dictate(student, id, 0, 70);
    val shared = key();

    // Closed in reverse order: the connection releases its row before the executor waits.
    try (val executor = Executors.newSingleThreadExecutor();
        val connection = dataSource.getConnection()) {
      connection.setAutoCommit(false);
      try (val insert =
          connection.prepareStatement(
              "INSERT INTO video_practice_answer (learner_id, youtube_video_id, language,"
                  + " exercise_kind, segment_start_ms, segment_end_ms, sentence, typed_text,"
                  + " correct_count, total_count, score, answered_at, study_date, outcome, context,"
                  + " client_answer_id)"
                  + " SELECT learner_id, youtube_video_id, language, exercise_kind,"
                  + " segment_start_ms, segment_end_ms, sentence, typed_text, correct_count,"
                  + " total_count, score, answered_at, study_date, outcome, context, ?"
                  + " FROM video_practice_answer WHERE learner_id ="
                  + " (SELECT id FROM video_learner WHERE user_id = ?)")) {
        insert.setString(1, shared);
        insert.setLong(2, student.id());
        insert.executeUpdate();
      }

      // When
      val response = executor.submit(() -> post(student, id, 1, dictation(1, shared, 90)));
      Awaitility.await()
          .atMost(Duration.ofSeconds(30))
          .until(
              () ->
                  jdbc.sql("SELECT count(*) FROM pg_locks WHERE NOT granted")
                          .query(Long.class)
                          .single()
                      > 0);
      connection.commit();

      // Then
      val body = api.json(response.get(60, TimeUnit.SECONDS), 200);
      assertFalse(body.path("sentenceCardCreated").asBoolean());
      assertEquals(1, body.path("progress").path("sentences").size(), body.toString());
      assertEquals(2, answers(student));
    }
  }

  @Test
  void twoDevicesAnsweringAtOnceBothCountAndKeepOneProgress() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "DICTATION");

    // When
    val statuses =
        together(
            List.<Callable<Integer>>of(
                () -> post(student, id, 0, dictation(0, key(), 20)).statusCode(),
                () -> post(student, id, 1, dictation(1, key(), 90)).statusCode(),
                () -> post(student, id, 0, dictation(0, key(), 60)).statusCode()));

    // Then
    assertEquals(List.of(200, 200, 200), statuses);
    val progress = mine(student, id).path("progress");
    assertFalse(progress.path("completedAt").isNull());
    assertEquals(2, progress.path("sentences").get(0).path("dictationTries").asInt());
    assertEquals(60, progress.path("sentences").get(0).path("dictationBest").asInt());
    assertEquals(1, rows("video_assignment_progress", id));
  }

  @Test
  void lessonAnswersEnterThePracticeHistoryAndMissedSentencesReview() throws Exception {
    // Given
    val student = student();
    val id = assigned(in(2), "SHADOW", "DICTATION");

    // When
    val missed = rate(student, id, 0, HARD);
    val fine = dictate(student, id, 1, 100);

    // Then
    assertTrue(missed.path("sentenceCardCreated").asBoolean(), missed.toString());
    assertFalse(fine.path("sentenceCardCreated").asBoolean(), fine.toString());
    assertEquals(
        List.of("MISSED", "FINE"),
        jdbc.sql(
                "SELECT a.outcome FROM video_practice_answer a"
                    + " JOIN video_learner l ON l.id = a.learner_id"
                    + " WHERE l.user_id = :user AND a.context = 'LESSON' ORDER BY a.id")
            .param("user", student.id())
            .query(String.class)
            .list());
  }

  @Test
  void theTeacherSeesSentenceFiguresAndTheWeakOnesFromOneStatement() throws Exception {
    // Given
    val first = student();
    val second = student();
    val third = student();
    val gone = student();
    val id = assigned(in(2), "SHADOW", "DICTATION");
    // Sentence 0: two of three weak, average 50. Sentence 1: all three weak, average 90.
    rate(first, id, 0, HARD);
    dictate(second, id, 0, 30);
    dictate(third, id, 0, 70);
    for (val student : List.of(first, second, third)) {
      rate(student, id, 1, HARD);
    }
    dictate(first, id, 1, 90);
    dictate(gone, id, 0, 10);
    api.remove(teacher, group, gone);

    // When
    val response = api.get(teacher, "/api/video-assignments/" + id);
    val statements = new ArrayList<String>();
    SqlStatementCapture.start(statements);
    workRepository.figuresOf(
        Long.parseLong(id), List.of(first.id(), second.id(), third.id()), List.of(0, 1), 60);
    SqlStatementCapture.stop();
    val detail = api.json(response, 200);

    // Then
    assertEquals(1, statements.size(), statements.toString());
    val zero = detail.path("sentences").get(0);
    assertEquals(3, zero.path("practised").asInt());
    assertEquals(1, zero.path("hard").asInt());
    assertEquals(2, zero.path("weak").asInt());
    assertEquals(50.0, zero.path("dictationAverage").asDouble());
    assertEquals(List.of(1, 0), ints(detail.path("weakCueIndexes")));
    assertFalse(response.body().toLowerCase().contains("audio"), response.body());
    assertFalse(response.body().contains("typed"), response.body());
    val one = api.json(api.get(teacher, studentPath(id, second)), 200);
    assertEquals(30, one.path("sentences").get(0).path("dictationBest").asInt());
    assertEquals("STARTED", one.path("student").path("status").asString());
    assertEquals(0, one.path("student").path("stepsDone").asInt());
  }

  @Test
  void aMistakeIsNamedByTheVideoAndNeverByAnotherLesson() throws Exception {
    // Given two lessons over one video that has a title of its own
    val student = student();
    val video = videoId();
    titleVideo(video, "The video itself");
    val first = assignedOver(video, "First lesson", "Good morning");
    val second = assignedOver(video, "Second lesson", "Good night");

    // When
    dictate(student, first, 0, 30);
    dictate(student, second, 0, 30);

    // Then
    val entries = api.json(api.get(student, "/api/me/mistakes"), 200).path("items");
    assertEquals(2, entries.size(), entries.toString());
    for (int index = 0; index < entries.size(); index++) {
      val entry = entries.get(index);
      assertEquals(
          "The video itself", entry.path("origins").get(0).path("title").asString(), "origin");
      assertEquals("The video itself", entry.path("sentence").path("videoTitle").asString());
    }
    val origins = api.json(api.get(student, "/api/me/mistakes/origins"), 200).path("items");
    assertEquals("The video itself", origins.get(0).path("title").asString());
    assertEquals(List.of("The video itself", "The video itself"), cardTitles(student));
  }

  @Test
  void aVideoWithoutATitleIsNotNamedAfterALesson() throws Exception {
    // Given
    val student = student();
    val id = assignedOver(videoId(), "Only lesson", "Good morning");

    // When
    dictate(student, id, 0, 30);

    // Then
    val entry = api.json(api.get(student, "/api/me/mistakes"), 200).path("items").get(0);
    assertEquals("", entry.path("origins").get(0).path("title").asString(), entry.toString());
    assertEquals("", entry.path("sentence").path("videoTitle").asString(), entry.toString());
    assertEquals(List.of(""), cardTitles(student));
  }

  private List<String> cardTitles(final LessonApi.Person student) throws Exception {
    val cards = api.json(api.get(student, "/api/review/cards"), 200).path("items");
    return cards
        .valueStream()
        .map(card -> card.path("sentence").path("videoTitle").asString())
        .toList();
  }

  private static String videoId() {
    return UUID.randomUUID().toString().replace("-", "").substring(0, 11);
  }

  private void titleVideo(final String videoId, final String title) {
    jdbc.sql(
            "INSERT INTO video_source (youtube_video_id, title, created_at, updated_at)"
                + " VALUES (:video, :title, now(), now())")
        .param("video", videoId)
        .param("title", title)
        .update();
  }

  private String assignedOver(final String videoId, final String title, final String sentence)
      throws Exception {
    val content = LessonApi.content(title);
    content.put("videoId", videoId);
    content.put("cues", List.of(cue(0, sentence), cue(1, "See you")));
    val lesson = api.created(teacher, content).path("id").asString();
    api.json(api.save(teacher, lesson, 1, content), 201);
    val terms = terms(clock.instant(), in(2), group);
    terms.put("steps", List.of("DICTATION"));
    return api.json(api.assign(teacher, lesson, terms), 201).path("id").asString();
  }

  private LessonApi.Person student() throws Exception {
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    return student;
  }

  private String assigned(final Instant due, final String... steps) throws Exception {
    return assignedFrom(clock.instant(), due, steps);
  }

  /** A lesson of three captions whose first two are key sentences. */
  private String assignedFrom(final Instant opens, final Instant due, final String... steps)
      throws Exception {
    val content = LessonApi.content("Work");
    content.put(
        "cues", List.of(cue(0, KEY_SENTENCES.get(0)), cue(1, KEY_SENTENCES.get(1)), cue(2, "Bye")));
    content.put("keyCueIndexes", List.of(0, 1));
    val lesson = api.created(teacher, content).path("id").asString();
    api.json(api.save(teacher, lesson, 1, content), 201);
    val terms = terms(opens, due, group);
    terms.put("steps", List.of(steps));
    return api.json(api.assign(teacher, lesson, terms), 201).path("id").asString();
  }

  private HttpResponse<String> put(final LessonApi.Person person, final String id, final int cue)
      throws Exception {
    return http.request(
        port, "PUT", MINE + id + "/sentences/" + cue + "/watched", person.token(), null);
  }

  private JsonNode watch(
      final LessonApi.Person person, final String id, final int cue, final int status)
      throws Exception {
    return api.json(put(person, id, cue), status);
  }

  private HttpResponse<String> post(
      final LessonApi.Person person, final String id, final int cue, final Object body)
      throws Exception {
    return api.post(person, MINE + id + "/sentences/" + cue + "/answers", body);
  }

  private JsonNode rate(
      final LessonApi.Person person, final String id, final int cue, final String rating)
      throws Exception {
    return api.json(post(person, id, cue, rating(key(), rating)), 200);
  }

  private JsonNode dictate(
      final LessonApi.Person person, final String id, final int cue, final int score)
      throws Exception {
    return api.json(post(person, id, cue, dictation(cue, key(), score)), 200);
  }

  private static String key() {
    return UUID.randomUUID().toString();
  }

  private static Map<String, Object> rating(final String key, final String rating) {
    return new HashMap<>(Map.of("clientAnswerId", key, "kind", "SHADOWING", "selfRating", rating));
  }

  /** Types the first words of a ten-word key sentence, so that many of every hundred are right. */
  private static Map<String, Object> dictation(final int cue, final String key, final int score) {
    val words = KEY_SENTENCES.get(cue).split(" ");
    val typed =
        score == 0 ? " " : String.join(" ", List.of(words).subList(0, score / words.length));
    return new HashMap<>(Map.of("clientAnswerId", key, "kind", "DICTATION", "typed", typed));
  }

  private JsonNode mine(final LessonApi.Person person, final String id) throws Exception {
    return api.json(api.get(person, MINE + id), 200);
  }

  private JsonNode detail(final String id) throws Exception {
    return api.json(api.get(teacher, "/api/video-assignments/" + id), 200);
  }

  private JsonNode students(final String id) throws Exception {
    return api.json(api.get(teacher, "/api/video-assignments/" + id + "/students"), 200)
        .path("items");
  }

  private static String studentPath(final String id, final LessonApi.Person student) {
    return "/api/video-assignments/" + id + "/students/" + student.id();
  }

  private Instant in(final int days) {
    return clock.instant().plus(Duration.ofDays(days));
  }

  private long rows(final String table, final String assignmentId) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE assignment_id = :id")
        .param("id", Long.valueOf(assignmentId))
        .query(Long.class)
        .single();
  }

  private long answers(final LessonApi.Person student) {
    return jdbc.sql(
            "SELECT count(*) FROM video_practice_answer a"
                + " JOIN video_learner l ON l.id = a.learner_id WHERE l.user_id = :user")
        .param("user", student.id())
        .query(Long.class)
        .single();
  }

  private static List<Integer> ints(final JsonNode array) {
    val values = new ArrayList<Integer>();
    array.forEach(node -> values.add(node.asInt()));
    return values;
  }

  private void assertCode(
      final HttpResponse<String> response, final int status, final String code) {
    assertEquals(status, response.statusCode(), response.body());
    assertEquals(code, json.readTree(response.body()).path("code").asString(), response.body());
  }

  private static <T> List<T> together(final List<Callable<T>> calls) throws Exception {
    val barrier = new CyclicBarrier(calls.size());
    try (val executor = Executors.newFixedThreadPool(calls.size())) {
      val futures =
          calls.stream()
              .map(
                  call ->
                      executor.submit(
                          () -> {
                            barrier.await(30, TimeUnit.SECONDS);
                            return call.call();
                          }))
              .toList();
      val results = new ArrayList<T>();
      for (val future : futures) {
        results.add(future.get(60, TimeUnit.SECONDS));
      }
      return results;
    }
  }
}
