package io.trellis.app.assessment;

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
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Right, partly or wrong per question, apart from the key. */
@SecurityTestContext
@RequiredArgsConstructor
class ExamResultMarksTest {
  private static final List<String> HELD_FIELDS = List.of("points", "answerKey", "explanation");

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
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
  void marksWaitForTheLastAttemptWhileOwnAnswersShowAtOnce() throws Exception {
    // Given
    val round =
        assign(
            with(
                with(exam(release("FINAL", "FINAL", "CLOSED")), "maxAttempts", 2),
                "statementScoring",
                "PARTIAL"));
    val first = attempts.started(student, round);
    api.json(
        attempts.handIn(
            student,
            first,
            List.of(
                to(first, "single", Map.of("optionIds", List.of("B"))),
                to(first, "multiple", Map.of("optionIds", List.of("A"))),
                to(first, "truth", Map.of("value", true)),
                to(
                    first,
                    "group",
                    Map.of(
                        "statementAnswers",
                        List.of(
                            Map.of("statementId", "s1", "value", true),
                            Map.of("statementId", "s2", "value", true)))))),
        200);

    // When
    val oneLeft = result(first);
    val second = attempts.started(student, round);
    val writingTheLast = result(first);
    api.json(attempts.handIn(student, second, List.of(rightAnswers(second))), 200);
    val noneLeft = result(first);

    // Then
    for (val held : List.of(oneLeft, writingTheLast)) {
      assertEquals(
          "B", question(held, "single").path("response").path("optionIds").path(0).asString());
      assertNone(held, "mark");
      assertHeld(held);
    }
    assertEquals("WRONG", mark(noneLeft, "single"));
    assertEquals("WRONG", mark(noneLeft, "multiple"));
    assertEquals("RIGHT", mark(noneLeft, "truth"));
    assertEquals("PARTLY", mark(noneLeft, "group"));
    assertEquals("WRONG", mark(noneLeft, "short"));
    assertHeld(noneLeft);
  }

  @Test
  void withUnlimitedAttemptsMarksOpenOnlyWhenTheRoundCloses() throws Exception {
    // Given
    val round = assign(with(exam(release("FINAL", "FINAL", "CLOSED")), "maxAttempts", null));
    val attempt = handedIn(round);

    // When
    val open = result(attempt);
    close(round);
    val closed = result(attempt);

    // Then
    assertNone(open, "mark");
    assertHeld(open);
    assertEquals("RIGHT", mark(closed, "single"));
    assertTrue(question(closed, "single").has("answerKey"));
  }

  @Test
  void anEssayWaitsForGradingWhileTheOtherQuestionsAreMarked() throws Exception {
    // Given
    val round = assign(exam(release("FINAL", "FINAL", "CLOSED")));
    val attempt = attempts.started(student, round);
    val essay = to(attempt, "essay", Map.of("text", "Because"));
    api.json(
        attempts.handIn(
            student,
            attempt,
            List.of(essay, to(attempt, "single", Map.of("optionIds", List.of("A"))))),
        200);

    // When
    val waiting = result(attempt);
    api.json(
        api.post(
            teacher,
            "/api/exam-attempts/" + attempt.path("id").asString() + "/grades",
            Map.of(
                "gradeNumber",
                1,
                "items",
                List.of(
                    Map.of(
                        "questionRevisionId",
                        AttemptApi.questionId(attempt, "essay"),
                        "points",
                        "0.5")))),
        200);
    val marked = result(attempt);

    // Then
    assertEquals("WAITING", waiting.path("status").asString());
    assertFalse(waiting.has("score"));
    assertEquals("WAITING", mark(waiting, "essay"));
    assertEquals("RIGHT", mark(waiting, "single"));
    assertEquals("WRONG", mark(waiting, "truth"));
    assertHeld(waiting);
    assertEquals("RELEASED", marked.path("status").asString());
    assertEquals("PARTLY", mark(marked, "essay"));
    assertHeld(marked);
  }

  @Test
  void marksThatAreNeverReleasedStayShutAlsoAfterClosing() throws Exception {
    // Given
    val answersOnly =
        assign(with(exam(release("FINAL", "FINAL", "NEVER")), "release", marksNever("FINAL")));
    val nothing = assign(exam(release("NEVER", "NEVER", "NEVER")));
    val withEssay =
        assign(with(exam(release("FINAL", "FINAL", "NEVER")), "release", marksNever("FINAL")));
    val onAnswersOnly = handedIn(answersOnly);
    val onNothing = handedIn(nothing);
    val onEssay = attempts.started(student, withEssay);
    api.json(
        attempts.handIn(student, onEssay, List.of(to(onEssay, "essay", Map.of("text", "Because")))),
        200);

    // When
    close(answersOnly);
    close(nothing);

    // Then
    val answers = result(onAnswersOnly);
    assertTrue(question(answers, "single").has("response"));
    assertNone(answers, "mark");
    assertHeld(answers);
    assertFalse(result(onNothing).has("sections"));
    assertFalse(result(onEssay).has("sections"));
  }

  @Test
  void theTeacherChoosesMarksAndAnExamThatSaysNothingFollowsItsScore() throws Exception {
    // Given
    val unsaid =
        Map.of(
            "score", "CLOSED", "responses", "FINAL", "answers", "NEVER", "explanations", "NEVER");
    val exam = assign(with(exam(release("FINAL", "FINAL", "NEVER")), "release", unsaid));
    val practice = assign(with(with(exam(unsaid), "mode", "PRACTICE"), "name", "Practice"));

    // When
    val defaulted = stored(exam);
    update(exam, marksNever("FINAL"));
    val chosen = stored(exam);
    update(exam, unsaid);
    val kept = stored(exam);

    // Then
    assertEquals("CLOSED", defaulted.path("settings").path("release").path("marks").asString());
    assertEquals(
        "NEVER", stored(practice).path("settings").path("release").path("marks").asString());
    assertEquals("NEVER", chosen.path("settings").path("release").path("marks").asString());
    assertEquals("NEVER", kept.path("settings").path("release").path("marks").asString());
  }

  private Map<String, Object> exam(final Map<String, String> release) {
    return with(with(settings("Marks", classId), "release", release), "releaseAtHandIn", true);
  }

  /** The marks are left to their default, which follows the score. */
  private static Map<String, String> release(
      final String score, final String responses, final String answers) {
    return Map.of(
        "score", score, "responses", responses, "answers", answers, "explanations", answers);
  }

  private static Map<String, String> marksNever(final String responses) {
    return Map.of(
        "score",
        "FINAL",
        "responses",
        responses,
        "answers",
        "NEVER",
        "explanations",
        "NEVER",
        "marks",
        "NEVER");
  }

  private JsonNode assign(final Map<String, Object> wanted) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private JsonNode stored(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round)), 200);
  }

  private void update(final JsonNode round, final Map<String, String> release) throws Exception {
    val version = stored(round).path("version").asLong();
    api.json(
        api.put(
            teacher,
            path(round),
            version,
            Map.of("settings", with(exam(release("FINAL", "FINAL", "NEVER")), "release", release))),
        200);
  }

  private void close(final JsonNode round) throws Exception {
    val version = stored(round).path("version").asLong();
    api.json(
        api.command(teacher, path(round) + "/close", version, Map.of("reason", "Because")), 200);
  }

  private JsonNode handedIn(final JsonNode round) throws Exception {
    val attempt = attempts.started(student, round);
    api.json(attempts.handIn(student, attempt, List.of(rightAnswers(attempt))), 200);
    return attempt;
  }

  private JsonNode result(final JsonNode attempt) throws Exception {
    return api.json(api.get(student, AttemptApi.path(attempt) + "/result"), 200);
  }

  private static JsonNode question(final JsonNode result, final String prompt) {
    for (val question : result.path("sections").path(0).path("questions")) {
      if (question.path("prompt").asString().equals(prompt)) {
        return question;
      }
    }
    throw new AssertionError("No question " + prompt + " in " + result);
  }

  private static String mark(final JsonNode result, final String prompt) {
    return question(result, prompt).path("mark").asString();
  }

  private static void assertNone(final JsonNode result, final String field) {
    val questions = result.path("sections").path(0).path("questions");
    assertEquals(8, questions.size(), result.toString());
    for (val question : questions) {
      assertFalse(question.has(field), question.toString());
    }
  }

  private static void assertHeld(final JsonNode result) {
    HELD_FIELDS.forEach(field -> assertNone(result, field));
  }
}
