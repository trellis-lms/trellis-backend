package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.questionId;
import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.assessment.application.grading.usecase.ScoreOlderAttemptsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Every way a paper is handed in gives it one grade, and tells the teacher when it waits. */
@SecurityTestContext
@RequiredArgsConstructor
class AttemptScoringTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final SettleDueAttemptsUseCase settleDueAttempts;
  private final ScoreOlderAttemptsUseCase scoreOlderAttempts;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAStudentAndAnExamOfEveryType() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = attempts.createFullExam(teacher);
  }

  @Test
  void twentyHandInsAtOnceGiveOnePaperOneGradeAndOneNotice() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Race", classId)));
    val answers =
        Stream.concat(
                Arrays.stream(rightAnswers(attempt)),
                Stream.of(to(attempt, "essay", Map.of("text", "Because"))))
            .toList();
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 20; i++) {
      calls.add(() -> attempts.handIn(student, attempt, answers));
    }

    // When
    val responses = race(calls);

    // Then
    val receipts = responses.stream().map(response -> api.json(response, 200)).distinct().toList();
    assertEquals(1, receipts.size());
    assertEquals(1, grades(attempt));
    assertGrade(attempt, "7.00", "8.00", 1);
    assertEquals(8, items(attempt));
    assertEquals(1, notices(attempt));
  }

  @Test
  void handInsWithDifferentAnswersGiveOneReceiptAndKeepOneSetOfAnswers() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Two papers", classId)));
    val right = List.of(to(attempt, "truth", Map.of("value", true)));
    val wrong = List.of(to(attempt, "truth", Map.of("value", false)));
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 20; i++) {
      val sent = i % 2 == 0 ? right : wrong;
      calls.add(() -> attempts.handIn(student, attempt, sent));
    }

    // When
    val receipts =
        race(calls).stream().map(response -> api.json(response, 200)).distinct().toList();
    val stored = answerOf(attempt);
    val score = scoreOf(attempt);
    // A newer version than the stored one, so only the hand-in itself can keep it out.
    val later =
        List.of(
            AttemptApi.answer(
                questionId(attempt, "truth"), Map.of("value", !stored.contains("true")), 1));
    val resent = api.json(attempts.handIn(student, attempt, later), 200);

    // Then
    assertEquals(1, receipts.size(), receipts.toString());
    assertEquals(receipts.getFirst(), resent);
    assertEquals(1, grades(attempt));
    assertEquals(stored, answerOf(attempt));
    assertEquals(score, scoreOf(attempt));
    assertEquals(new BigDecimal(stored.contains("true") ? "1.00" : "0.00"), score);
  }

  @Test
  void theNoticeNamesTheStudentByAliasAndPointsAtThePaper() throws Exception {
    // Given
    val round = assign(settings("Midterm", classId));
    api.json(
        api.put(
            teacher,
            path(round) + "/participants/" + student.id() + "/alias",
            0,
            Map.of("alias", "Seat 7", "reason", "Anonymous marking")),
        200);
    val attempt = attempts.started(student, round);

    // When
    api.json(
        attempts.handIn(student, attempt, List.of(to(attempt, "essay", Map.of("text", "x")))), 200);

    // Then
    val notice =
        jdbc.sql(
                "SELECT payload ->> 'kind' AS kind, payload ->> 'subject' AS subject,"
                    + " payload ->> 'context' AS context, payload ->> 'targetType' AS target,"
                    + " payload ->> 'targetId' AS target_id, payload ->> 'dedupeKey' AS dedupe,"
                    + " payload -> 'recipientIds' ->> 0 AS recipient FROM outbox_event"
                    + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ?")
            .param(attempt.path("id").asString())
            .query()
            .singleRow();
    assertEquals("HAND_IN", notice.get("kind"));
    assertEquals("Seat 7", notice.get("subject"));
    assertEquals("Midterm", notice.get("context"));
    assertEquals("EXAM_ATTEMPT", notice.get("target"));
    assertEquals(attempt.path("id").asString(), notice.get("target_id"));
    assertEquals(attempt.path("id").asString(), notice.get("dedupe"));
    assertEquals(teacher.id().toString(), notice.get("recipient"));
  }

  @Test
  void aNoticeAboutAStudentWithoutANameIsNamedAfterTheRound() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Nameless", classId)));
    jdbc.sql("UPDATE users SET display_name = ' ' WHERE id = ?").param(student.id()).update();

    // When
    api.json(
        attempts.handIn(student, attempt, List.of(to(attempt, "essay", Map.of("text", "x")))), 200);

    // Then
    val subject =
        jdbc.sql(
                "SELECT payload ->> 'subject' FROM outbox_event"
                    + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ?")
            .param(attempt.path("id").asString())
            .query(String.class)
            .single();
    assertEquals("Nameless", subject);
  }

  @Test
  void aPaperWithNothingForTheTeacherSendsNoNotice() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Quiet", classId)));
    val blank = to(attempt, "essay", Map.of("text", " \u3000\n"));

    // When
    api.json(attempts.handIn(student, attempt, List.of(blank)), 200);

    // Then
    assertGrade(attempt, "0.00", "8.00", 0);
    assertEquals(0, notices(attempt));
  }

  @Test
  void theClockTheJobTheLeaveLimitAndTheTeacherAllGrade() throws Exception {
    // Given
    val onRead = started(with(settings("Read", classId), "durationMinutes", 1));
    val byJob = started(with(settings("Job", classId), "durationMinutes", 1));
    val atDeadline = started(with(settings("Edge", classId), "durationMinutes", 1));
    val byLeaves = started(with(settings("Leaves", classId), "leaveLimit", 1));
    val closing = assign(settings("Close", classId));
    val byTeacher = attempts.started(student, closing);
    for (val attempt : List.of(onRead, byJob, atDeadline, byLeaves, byTeacher)) {
      api.json(attempts.save(student, attempt, rightAnswers(attempt)), 200);
    }

    // When
    clock.advance(Duration.ofMinutes(1));
    api.json(attempts.handIn(student, atDeadline, null), 200);
    clock.advance(Duration.ofMinutes(1));
    api.json(attempts.read(student, onRead), 200);
    settleDueAttempts.execute(RequestContext.system("test", clock));
    api.json(
        attempts.leave(
            student,
            byLeaves,
            Map.of("clientEventId", "a", "kind", "LEFT", "leftAt", clock.instant().toString())),
        200);
    val version = api.json(api.get(teacher, path(closing)), 200).path("version").asLong();
    api.json(
        api.command(
            teacher,
            path(closing) + "/close",
            version,
            Map.of("reason", "Bell", "confirmRunning", true)),
        200);

    // Then
    assertEquals("CLOCK", kind(onRead));
    assertEquals("CLOCK", kind(byJob));
    assertEquals("CLOCK", kind(atDeadline));
    assertEquals("LEAVE_LIMIT", kind(byLeaves));
    assertEquals("TEACHER_CLOSED", kind(byTeacher));
    for (val attempt : List.of(onRead, byJob, atDeadline, byLeaves, byTeacher)) {
      assertEquals(1, grades(attempt));
      assertGrade(attempt, "7.00", "8.00", 0);
    }
  }

  @Test
  void aFailureWhileScoringLeavesThePaperRunningWithNoGradeAndNoNotice() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Fails", classId)));
    val essay = List.of(to(attempt, "essay", Map.of("text", "x")));
    val id = attempt.path("id").asString();
    jdbc.sql(
            "CREATE FUNCTION refuse_notice() RETURNS trigger LANGUAGE plpgsql AS"
                + " $$ BEGIN RAISE EXCEPTION 'refused'; END $$")
        .update();
    jdbc.sql(
            "CREATE TRIGGER refuse_notice BEFORE INSERT ON outbox_event FOR EACH ROW"
                + " WHEN (NEW.aggregate_type = 'ExamAttempt' AND NEW.aggregate_id = '"
                + id
                + "') EXECUTE FUNCTION refuse_notice()")
        .update();

    // When
    final HttpResponse<String> failed;
    try {
      failed = attempts.handIn(student, attempt, essay);
    } finally {
      jdbc.sql("DROP TRIGGER refuse_notice ON outbox_event").update();
      jdbc.sql("DROP FUNCTION refuse_notice()").update();
    }

    // Then
    assertTrue(failed.statusCode() >= 500, failed.body());
    assertEquals("RUNNING", column(attempt, "state"));
    assertEquals(0, grades(attempt));
    assertEquals(0, notices(attempt));
    api.json(attempts.handIn(student, attempt, essay), 200);
    assertEquals(1, grades(attempt));
    assertEquals(1, notices(attempt));
  }

  @Test
  void aNewRevisionOfTheExamChangesNothingOfARoundGivenBefore() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Pinned", classId)));
    val exam = api.json(api.get(teacher, AssessmentApi.EXAMS + "/" + examId), 200);
    api.json(
        api.put(
            teacher,
            AssessmentApi.EXAMS + "/" + examId + "/content",
            exam.path("revision").asLong(),
            AssessmentApi.exam(
                "Every type", AssessmentApi.written(5, AssessmentApi.singleChoice("replaced")))),
        200);

    // When
    api.json(attempts.handIn(student, attempt, List.of(rightAnswers(attempt))), 200);

    // Then
    assertGrade(attempt, "7.00", "8.00", 0);
  }

  @Test
  void aGroupIsMarkedAsTheRoundSays() throws Exception {
    // Given
    val partial = started(with(settings("Partial", classId), "statementScoring", "PARTIAL"));
    val whole = started(settings("Whole", classId));
    val half =
        Map.<String, Object>of(
            "statementAnswers", List.of(Map.of("statementId", "s1", "value", true)));

    // When
    for (val attempt : List.of(partial, whole)) {
      api.json(attempts.handIn(student, attempt, List.of(to(attempt, "group", half))), 200);
    }

    // Then
    assertGrade(partial, "0.50", "8.00", 0);
    assertGrade(whole, "0.00", "8.00", 0);
  }

  @Test
  void anAnswerThatCannotBeReadIsLeftToTheTeacher() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Broken", classId)));
    api.json(attempts.save(student, attempt, rightAnswers(attempt)), 200);
    jdbc.sql(
            "UPDATE exam_attempt_answer SET response = CAST('{\"optionIds\": 7}' AS jsonb)"
                + " WHERE attempt_id = ? AND question_revision_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .param(Long.parseLong(AttemptApi.questionId(attempt, "single")))
        .update();
    clock.advance(Duration.ofMinutes(31));

    // When
    settleDueAttempts.execute(RequestContext.system("test", clock));

    // Then
    assertGrade(attempt, "6.00", "8.00", 1);
  }

  @Test
  void aPaperHandedInBeforeScoringIsGradedByTheJobWithoutANotice() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Older", classId)));
    api.json(
        attempts.handIn(student, attempt, List.of(to(attempt, "essay", Map.of("text", "x")))), 200);
    forgetGrade(attempt);
    jdbc.sql("DELETE FROM outbox_event WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ?")
        .param(attempt.path("id").asString())
        .update();

    // When
    boolean more;
    do {
      more = scoreOlderAttempts.execute(RequestContext.system("test", clock));
    } while (more);

    // Then
    assertGrade(attempt, "0.00", "8.00", 1);
    assertEquals(0, notices(attempt));
  }

  @Test
  void theRoundsChoicesTakeDefaultsAndAreKeptWhenAnEditLeavesThemOut() throws Exception {
    // Given
    val exam = assign(settings("Exam", classId));
    val practice = assign(with(settings("Practice", classId), "mode", "PRACTICE"));
    assertEquals("ALL_OR_NOTHING", exam.path("settings").path("statementScoring").asString());
    assertFalse(exam.path("settings").path("releaseAtHandIn").asBoolean(true));
    assertTrue(practice.path("settings").path("releaseAtHandIn").asBoolean(false));
    val chosen =
        with(
            with(settings("Exam", classId), "statementScoring", "PARTIAL"),
            "releaseAtHandIn",
            true);
    val changed = api.json(update(exam, chosen, null), 200);

    // When
    val kept = api.json(update(changed, settings("Renamed", classId), null), 200);

    // Then
    assertEquals("PARTIAL", kept.path("settings").path("statementScoring").asString());
    assertTrue(kept.path("settings").path("releaseAtHandIn").asBoolean(false));
  }

  @Test
  void onceSomeoneStartedTheScoringIsFixedButTheReleaseIsNot() throws Exception {
    // Given
    val round = assign(settings("Started", classId));
    attempts.started(student, round);

    // When
    val refused =
        api.json(
            update(
                round,
                with(settings("Started", classId), "statementScoring", "PARTIAL"),
                "Changed my mind"),
            409);
    val allowed =
        api.json(
            update(
                round, with(settings("Started", classId), "releaseAtHandIn", true), "Open early"),
            200);

    // Then
    assertTrue(refused.toString().contains("statementScoring"), refused.toString());
    assertTrue(allowed.path("settings").path("releaseAtHandIn").asBoolean(false));
  }

  @Test
  void aHandInAfterTheDueDateReadsAsLateForTheStudentAndTheTeacher() throws Exception {
    // Given
    val due = new HashMap<>(settings("Due", classId));
    due.put("opensAt", clock.instant().toString());
    due.put("closesAt", clock.instant().plus(Duration.ofHours(1)).toString());
    due.put("dueAt", clock.instant().plus(Duration.ofMinutes(5)).toString());
    due.put("latePolicy", "UNTIL_CLOSE");
    val round = assign(due);
    val attempt = attempts.started(student, round);

    // When
    clock.advance(Duration.ofMinutes(10));
    api.json(attempts.handIn(student, attempt, null), 200);

    // Then
    assertTrue(
        api.json(api.get(student, AttemptApi.MINE), 200)
            .path("items")
            .path(0)
            .path("late")
            .asBoolean(false));
    val row = api.json(api.get(teacher, path(round) + "/participants"), 200).path("items").path(0);
    assertTrue(row.path("late").asBoolean(false));
    assertEquals("STUDENT", row.path("handInKind").asString());
    assertEquals(clock.instant().toString(), row.path("handedInAt").asString());
  }

  private JsonNode started(final Map<String, Object> settings) throws Exception {
    return attempts.started(student, assign(settings));
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private HttpResponse<String> update(
      final JsonNode round, final Map<String, Object> settings, final String reason)
      throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    val body = new HashMap<String, Object>(Map.of("settings", settings));
    if (reason != null) {
      body.put("reason", reason);
    }
    return api.put(teacher, path(round), version, body);
  }

  private void forgetGrade(final JsonNode attempt) {
    val id = Long.parseLong(attempt.path("id").asString());
    jdbc.sql(
            "DELETE FROM exam_grade_item WHERE grade_id IN"
                + " (SELECT id FROM exam_grade WHERE attempt_id = ?)")
        .param(id)
        .update();
    jdbc.sql("DELETE FROM exam_grade WHERE attempt_id = ?").param(id).update();
  }

  private String answerOf(final JsonNode attempt) {
    return jdbc.sql("SELECT response::text FROM exam_attempt_answer WHERE attempt_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(String.class)
        .single();
  }

  private BigDecimal scoreOf(final JsonNode attempt) {
    return jdbc.sql("SELECT score FROM exam_grade WHERE attempt_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(BigDecimal.class)
        .single();
  }

  private int grades(final JsonNode attempt) {
    return count("SELECT count(*) FROM exam_grade WHERE attempt_id = ?", attempt);
  }

  private int items(final JsonNode attempt) {
    return count(
        "SELECT count(*) FROM exam_grade_item i JOIN exam_grade g ON g.id = i.grade_id"
            + " WHERE g.attempt_id = ?",
        attempt);
  }

  private int count(final String sql, final JsonNode attempt) {
    return jdbc.sql(sql)
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int notices(final JsonNode attempt) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event"
                + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ?")
        .param(attempt.path("id").asString())
        .query(Integer.class)
        .single();
  }

  private void assertGrade(
      final JsonNode attempt, final String score, final String maximum, final int pending) {
    val row =
        jdbc.sql(
                "SELECT score, max_score, pending_count, graded_by FROM exam_grade"
                    + " WHERE attempt_id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query()
            .singleRow();
    assertEquals(new BigDecimal(score), row.get("score"));
    assertEquals(new BigDecimal(maximum), row.get("max_score"));
    assertEquals(pending, row.get("pending_count"));
    assertEquals(null, row.get("graded_by"));
  }

  private String kind(final JsonNode attempt) {
    return column(attempt, "hand_in_kind");
  }

  private String column(final JsonNode attempt, final String name) {
    return jdbc.sql("SELECT " + name + " FROM exam_attempt WHERE id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(String.class)
        .single();
  }

  private static List<HttpResponse<String>> race(final List<Callable<HttpResponse<String>>> calls)
      throws Exception {
    val gate = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(calls.size())) {
      val running = new ArrayList<Future<HttpResponse<String>>>();
      for (val call : calls) {
        running.add(
            pool.submit(
                () -> {
                  gate.await();
                  return call.call();
                }));
      }
      gate.countDown();
      val results = new ArrayList<HttpResponse<String>>();
      for (val future : running) {
        results.add(future.get());
      }
      return results;
    }
  }
}
