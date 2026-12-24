package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.EXPLANATION;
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
import io.trellis.common.time.MutableClock;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** The teacher reads a paper, scores the essay and changes it. */
@SecurityTestContext
@RequiredArgsConstructor
class HandGradingTest {
  private static final String PAPERS = "/api/exam-attempts/";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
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
  void theTeacherReadsThePaperWithItsKeyAndAMaskedAddress() throws Exception {
    // Given
    val attempt = handedIn(assign());

    // When
    val paper = paper(attempt);

    // Then
    assertEquals(student.id().toString(), paper.path("studentId").asString());
    assertEquals(1, paper.path("gradeNumber").asInt());
    assertEquals(7, paper.path("score").asInt());
    assertEquals(1, paper.path("pendingCount").asInt());
    assertEquals("TO_MARK", paper.path("paperStatus").asString());
    assertTrue(paper.path("networkAddress").asString().endsWith("*"), paper.toString());
    assertFalse(paper.toString().contains("127.0.0.1"));
    val essay = question(paper, "essay");
    assertTrue(essay.path("manual").asBoolean());
    assertEquals("Because", essay.path("response").path("text").asString());
    val single = question(paper, "single");
    assertFalse(single.path("manual").asBoolean());
    assertEquals(EXPLANATION, single.path("explanation").asString());
    assertEquals("A", single.path("answerKey").path("correctOptionIds").path(0).asString());
    assertEquals(1, paper.path("papers").size());
    assertFalse(paper.path("papers").path(0).path("counted").asBoolean());
  }

  @Test
  void theNeighboursFollowTheRoundsListOfStudents() throws Exception {
    // Given
    val round = assign();
    val second = api.student();
    api.join(teacher, classId, second);
    val first = handedIn(round);
    val other = handedIn(round, second);

    // When
    val rows = api.json(api.get(teacher, path(round) + "/participants"), 200).path("items");
    val opened = paper(first);
    val followsFirst = rows.path(0).path("studentId").asString().equals(student.id().toString());

    // Then
    val link = followsFirst ? "nextAttemptId" : "previousAttemptId";
    assertEquals(other.path("id").asString(), opened.path(link).asString(), opened.toString());
  }

  @Test
  void aScoreAndCommentMakeANewGradeAndReadTheNotice() throws Exception {
    // Given
    val attempt = handedIn(assign());
    notice(attempt);

    // When
    val graded = api.json(grade(attempt, 1, null, essay(attempt, "0.75", " Fine ")), 200);

    // Then
    assertEquals(2, graded.path("gradeNumber").asInt());
    assertEquals("READY", graded.path("paperStatus").asString());
    assertEquals("7.75", graded.path("score").asString());
    assertEquals("Fine", question(graded, "essay").path("feedback").asString());
    assertEquals(0, unreadNotices(attempt));
    val history = history(attempt);
    assertEquals(2, history.size());
    assertFalse(history.path(0).path("automatic").asBoolean());
    assertFalse(history.path(0).path("gradedByName").asString().isBlank());
    assertTrue(history.path(1).path("automatic").asBoolean());
  }

  @Test
  void changingAGivenScoreNeedsAReasonAndTheSameContentWritesNothing() throws Exception {
    // Given
    val attempt = handedIn(assign());
    api.json(grade(attempt, 1, null, essay(attempt, "0.5", null)), 200);

    // When / Then
    api.json(grade(attempt, 2, null, essay(attempt, "1", null)), 422);
    api.json(grade(attempt, 2, " ", essay(attempt, "0.5", "Added")), 422);
    api.json(grade(attempt, 2, null, essay(attempt, "0.50", null)), 200);
    assertEquals(2, grades(attempt));
    val changed = api.json(grade(attempt, 2, "Read again", essay(attempt, "1", null)), 200);
    assertEquals(3, changed.path("gradeNumber").asInt());
    assertEquals("Read again", history(attempt).path(0).path("reason").asString());
  }

  @Test
  void pointsThatDoNotFitAndQuestionsAMachineMarkedAreRefused() throws Exception {
    // Given
    val attempt = handedIn(assign());

    // When / Then
    for (val points : List.of("1.01", "-1", "0.005")) {
      api.json(grade(attempt, 1, null, essay(attempt, points, null)), 422);
    }
    api.json(grade(attempt, 1, null, item(attempt, "single", "0", null)), 422);
    api.json(grade(attempt, 1, null, Map.of("questionRevisionId", "1", "points", 1)), 422);
    api.json(grade(attempt, 1, null, essay(attempt, "1", null), essay(attempt, "0", null)), 422);
    api.json(grade(attempt, 1, null, essay(attempt, "1", "x".repeat(2001))), 422);
    assertEquals(1, grades(attempt));
  }

  @Test
  void twoTabsSavingAtOnceGiveOneConflict() throws Exception {
    // Given
    val attempt = handedIn(assign());
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    calls.add(() -> grade(attempt, 1, null, essay(attempt, "0.5", null)));
    calls.add(() -> grade(attempt, 1, null, essay(attempt, "1", null)));

    // When
    final List<Integer> statuses = new ArrayList<>();
    try (val pool = Executors.newFixedThreadPool(2)) {
      for (val result : pool.invokeAll(calls)) {
        statuses.add(result.get().statusCode());
      }
    }

    // Then
    assertEquals(List.of(200, 409), statuses.stream().sorted().toList());
    assertEquals(2, grades(attempt));
  }

  @Test
  void anotherTeacherAStudentAndARunningPaperGetNothing() throws Exception {
    // Given
    val round = assign();
    val running = attempts.started(student, round);
    val other = api.teacher();

    // When / Then
    api.json(api.get(teacher, PAPERS + running.path("id").asString()), 404);
    api.json(attempts.handIn(student, running, null), 200);
    val at = PAPERS + running.path("id").asString();
    for (val suffix : List.of("", "/grades")) {
      api.json(api.get(other, at + suffix), 404);
      api.json(api.get(student, at + suffix), 403);
    }
    api.json(api.post(other, at + "/grades", body(1, null, List.of())), 404);
    api.json(api.post(student, at + "/grades", body(1, null, List.of())), 403);
  }

  private JsonNode assign() throws Exception {
    val wanted = with(settings("Marking", new String[0]), "classIds", List.of(classId));
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private JsonNode handedIn(final JsonNode round) throws Exception {
    return handedIn(round, student);
  }

  /** Every machine-marked question right and the essay answered. */
  private JsonNode handedIn(final JsonNode round, final Person who) throws Exception {
    val attempt = attempts.started(who, round);
    val answers = new ArrayList<Object>(List.of(rightAnswers(attempt)));
    answers.add(to(attempt, "essay", Map.of("text", "Because")));
    api.json(attempts.handIn(who, attempt, answers), 200);
    return attempt;
  }

  private JsonNode paper(final JsonNode attempt) throws Exception {
    return api.json(api.get(teacher, PAPERS + attempt.path("id").asString()), 200);
  }

  private JsonNode history(final JsonNode attempt) throws Exception {
    return api.json(api.get(teacher, PAPERS + attempt.path("id").asString() + "/grades"), 200)
        .path("items");
  }

  private HttpResponse<String> grade(
      final JsonNode attempt, final int number, final String reason, final Object... items)
      throws Exception {
    return api.post(
        teacher,
        PAPERS + attempt.path("id").asString() + "/grades",
        body(number, reason, List.of(items)));
  }

  private static Map<String, Object> body(
      final int number, final String reason, final List<?> items) {
    final Map<String, Object> body = new HashMap<>();
    body.put("gradeNumber", number);
    body.put("items", items);
    body.put("reason", reason);
    return body;
  }

  private static Map<String, Object> essay(
      final JsonNode attempt, final String points, final String feedback) {
    return item(attempt, "essay", points, feedback);
  }

  private static Map<String, Object> item(
      final JsonNode attempt, final String prompt, final String points, final String feedback) {
    final Map<String, Object> item = new HashMap<>();
    item.put("questionRevisionId", questionId(attempt, prompt));
    item.put("points", new BigDecimal(points));
    item.put("feedback", feedback);
    return item;
  }

  private static JsonNode question(final JsonNode paper, final String prompt) {
    for (val question : paper.path("sections").path(0).path("questions")) {
      if (question.path("prompt").asString().equals(prompt)) {
        return question;
      }
    }
    throw new AssertionError("No question " + prompt);
  }

  /** The inbox item the delivery of the hand-in notice would have made. */
  private void notice(final JsonNode attempt) {
    jdbc.sql(
            "INSERT INTO inbox_item (recipient_id, kind, subject, target_type, target_id,"
                + " dedupe_key, occurred_at, created_at)"
                + " VALUES (?, 'HAND_IN', 'x', 'EXAM_ATTEMPT', ?, ?, now(), now())")
        .param(teacher.id())
        .param(Long.parseLong(attempt.path("id").asString()))
        .param(attempt.path("id").asString())
        .update();
  }

  private int unreadNotices(final JsonNode attempt) {
    return jdbc.sql("SELECT count(*) FROM inbox_item WHERE target_id = ? AND read_at IS NULL")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int grades(final JsonNode attempt) {
    return jdbc.sql("SELECT count(*) FROM exam_grade WHERE attempt_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }
}
