package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.ACCEPTED_ANSWER;
import static io.trellis.app.assessment.AttemptApi.EXPLANATION;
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
import io.trellis.assessment.application.grading.usecase.ScoreOlderAttemptsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** What a student may read after handing in, and nothing more. */
@SecurityTestContext
@RequiredArgsConstructor
class AttemptResultTest {
  /** Field names that carry a key, an explanation or a score. */
  private static final List<String> SECRET_FIELDS =
      List.of(
          "\"answerKey\"",
          "\"explanation\"",
          "\"score\"",
          "\"maxScore\"",
          "\"correct\"",
          "\"correctOptionIds\"",
          "\"statementIsTrue\"",
          "\"acceptedAnswers\"",
          EXPLANATION);

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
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
  void withTheSettingOnEveryPurposeShowsTheResultAtOnce() throws Exception {
    for (val mode : List.of("EXAM", "HOMEWORK", "PRACTICE")) {
      // Given
      val round = assign(atOnce(mode, "FINAL", "FINAL", "FINAL", "FINAL"));

      // When
      val result = result(handedIn(round));

      // Then
      assertEquals("RELEASED", result.path("status").asString(), mode);
      assertEquals("7.0", result.path("score").decimalValue().setScale(1).toString(), mode);
      assertEquals(8, result.path("maxScore").asInt(), mode);
      val single = question(result, "single");
      assertEquals("A", single.path("response").path("optionIds").path(0).asString(), mode);
      val keyOpen = !mode.equals("EXAM");
      assertEquals(keyOpen, single.has("points"), mode);
      assertEquals(keyOpen, single.has("answerKey"), mode);
      assertEquals(keyOpen, single.has("explanation"), mode);
    }
  }

  @Test
  void anExamOpensItsAnswersAndExplanationsOnceTheRoundIsClosedOrArchived() throws Exception {
    // Given
    val round = assign(atOnce("EXAM", "FINAL", "FINAL", "FINAL", "FINAL"));
    val attempt = handedIn(round);
    val open = result(attempt);
    assertEquals(7, open.path("score").asInt());
    assertNoPoints(open);
    assertFalse(question(open, "single").has("answerKey"));

    // When
    close(round);
    val closed = result(attempt);
    command(round, "archive");
    val archived = result(attempt);

    // Then
    for (val result : List.of(closed, archived)) {
      val single = question(result, "single");
      assertEquals("A", single.path("answerKey").path("correctOptionIds").path(0).asString());
      assertEquals(1, single.path("points").asInt());
      assertEquals(EXPLANATION, single.path("explanation").asString());
    }
  }

  @Test
  void withTheSettingOffNothingIsReadableEvenAfterClosing() throws Exception {
    for (val mode : List.of("EXAM", "HOMEWORK", "PRACTICE")) {
      // Given
      val round =
          assign(with(atOnce(mode, "FINAL", "FINAL", "FINAL", "FINAL"), "releaseAtHandIn", false));
      val attempt = handedIn(round);

      // When
      close(round);
      val response = attempts.read(student, attempt);
      val result = resultResponse(student, attempt);

      // Then
      assertEquals(200, response.statusCode());
      assertWaiting(result);
      assertEquals(0, releases(attempt), mode);
    }
  }

  @Test
  void anAnsweredEssayWaitsForTheTeacherAndABlankOneDoesNot() throws Exception {
    // Given
    val round = assign(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"));
    val attempt = attempts.started(student, round);

    // When
    api.json(
        attempts.handIn(student, attempt, List.of(to(attempt, "essay", Map.of("text", "Because")))),
        200);

    // Then
    assertWaiting(resultResponse(student, attempt));
    assertEquals(0, releases(attempt));
    assertEquals("TO_MARK", participant(round).path("paperStatus").asString());
  }

  @Test
  void pointsPerQuestionShowOnlyWhereTheAnswersDoButTheTotalFollowsTheScoreRule() throws Exception {
    // Given
    val round = assign(atOnce("PRACTICE", "FINAL", "FINAL", "NEVER", "FINAL"));

    // When
    val result = result(handedIn(round));

    // Then
    assertEquals(7, result.path("score").asInt());
    assertNoPoints(result);
  }

  @Test
  void eachRuleOpensOnItsOwnSideOfClosingAndOfTheThreshold() throws Exception {
    // Given
    val closedRule = assign(atOnce("PRACTICE", "CLOSED", "NEVER", "NEVER", "NEVER"));
    val met =
        assign(with(atOnce("PRACTICE", "THRESHOLD", "NEVER", "NEVER", "NEVER"), "threshold", 7));
    val missed =
        assign(with(atOnce("PRACTICE", "THRESHOLD", "NEVER", "FINAL", "NEVER"), "threshold", 7.5));
    val never = assign(atOnce("PRACTICE", "NEVER", "NEVER", "NEVER", "NEVER"));
    val onClosed = handedIn(closedRule);
    val onMet = handedIn(met);
    val onMissed = handedIn(missed);
    val onNever = handedIn(never);

    // When
    val beforeClosing = resultResponse(student, onClosed);
    close(closedRule);
    close(missed);

    // Then
    assertWaiting(beforeClosing);
    assertEquals(7, result(onClosed).path("score").asInt());
    assertEquals(7, result(onMet).path("score").asInt());
    val under = result(onMissed);
    assertEquals("RELEASED", under.path("status").asString());
    assertFalse(under.has("score"));
    assertFalse(question(under, "single").has("points"));
    assertFalse(question(under, "single").has("response"));
    assertTrue(question(under, "single").has("answerKey"));
    assertWaiting(resultResponse(student, onNever));
    assertEquals(0, releases(onNever));
  }

  @Test
  void withIncorrectAnswersHiddenOnlyFullQuestionsShowPointsKeyAndExplanation() throws Exception {
    // Given
    val round =
        assign(
            with(
                atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"),
                "hideIncorrectAnswers",
                true));
    val attempt = attempts.started(student, round);

    // When
    api.json(
        attempts.handIn(
            student,
            attempt,
            List.of(
                to(attempt, "single", Map.of("optionIds", List.of("A"))),
                to(attempt, "truth", Map.of("value", false)))),
        200);
    val result = result(attempt);

    // Then
    assertEquals(1, result.path("score").asInt());
    for (val question : result.path("sections").path(0).path("questions")) {
      val right = question.path("prompt").asString().equals("single");
      assertEquals(right, question.has("points"), question.toString());
      assertEquals(right, question.has("answerKey"), question.toString());
      assertEquals(right, question.has("explanation"), question.toString());
      assertTrue(question.has("response"));
      assertEquals(right ? RIGHT_FIELDS : SHUT_FIELDS, fields(question));
    }
  }

  private static final Set<String> SHUT_FIELDS =
      Set.of("questionRevisionId", "type", "prompt", "content", "maxPoints", "response");

  private static final Set<String> RIGHT_FIELDS =
      Set.of(
          "questionRevisionId",
          "type",
          "prompt",
          "content",
          "maxPoints",
          "mark",
          "response",
          "points",
          "answerKey",
          "explanation");

  @Test
  void noStudentResponseHoldsAKeyOrAShutScore() throws Exception {
    // Given
    val round =
        assign(with(atOnce("EXAM", "CLOSED", "CLOSED", "CLOSED", "CLOSED"), "maxAttempts", 1));
    val attempt = attempts.started(student, round);
    val handIn = attempts.handIn(student, attempt, List.of(rightAnswers(attempt)));

    // When
    val responses =
        List.of(
            handIn,
            attempts.read(student, attempt),
            resultResponse(student, attempt),
            api.get(student, AttemptApi.MINE),
            api.get(student, AttemptApi.MINE + "/" + round.path("id").asString()));

    // Then
    for (val response : responses) {
      assertEquals(200, response.statusCode());
      for (val secret : SECRET_FIELDS) {
        assertFalse(response.body().contains(secret), secret + " in " + response.body());
      }
    }
    assertFalse(resultResponse(student, attempt).body().contains(ACCEPTED_ANSWER));
  }

  @Test
  void theListShowsTheScoreOnlyWhileThatPartIsOpen() throws Exception {
    // Given
    val round = assign(atOnce("PRACTICE", "CLOSED", "NEVER", "NEVER", "NEVER"));
    val attempt = handedIn(round);
    val before = mine();

    // When
    close(round);
    val after = mine();

    // Then
    assertFalse(before.has("score"));
    assertEquals("WAITING", before.path("resultStatus").asString());
    assertEquals("RELEASED", after.path("resultStatus").asString());
    assertEquals(attempt.path("id").asString(), before.path("lastHandedInAttemptId").asString());
    assertEquals(7, after.path("score").asInt());
    assertEquals(8, after.path("maxScore").asInt());
    val detail =
        api.json(api.get(student, AttemptApi.MINE + "/" + round.path("id").asString()), 200)
            .path("item");
    assertEquals(7, detail.path("score").asInt());
  }

  @Test
  void theListSaysAResultIsReleasedWhenOnlyTheAnswersAreOpen() throws Exception {
    // Given
    val round = assign(atOnce("PRACTICE", "NEVER", "NEVER", "FINAL", "NEVER"));
    val attempt = attempts.started(student, round);
    val before = mine();

    // When
    api.json(attempts.handIn(student, attempt, null), 200);
    val after = mine();

    // Then
    assertFalse(before.has("resultStatus"), before.toString());
    assertEquals("RELEASED", after.path("resultStatus").asString());
    assertFalse(after.has("score"));
    assertEquals("RELEASED", result(attempt).path("status").asString());
  }

  @Test
  void theReleasedGradeStaysWhenANewerOneExists() throws Exception {
    // Given
    val attempt = handedIn(assign(atOnce("PRACTICE", "FINAL", "NEVER", "NEVER", "NEVER")));

    // When
    jdbc.sql(
            "INSERT INTO exam_grade (attempt_id, number, score, max_score, pending_count,"
                + " created_at) VALUES (?, 2, 1, 8, 0, now())")
        .param(Long.parseLong(attempt.path("id").asString()))
        .update();

    // Then
    assertEquals(7, result(attempt).path("score").asInt());
    assertEquals(7, mine().path("score").asInt());
  }

  @Test
  void aRestrictedStudentAndACancelledRoundOpenNothing() throws Exception {
    // Given
    val barred = assign(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"));
    val cancelled = assign(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"));
    val onBarred = handedIn(barred);
    val onCancelled = handedIn(cancelled);

    // When
    api.json(
        api.post(
            teacher,
            path(barred) + "/participants/restrict",
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Copying")),
        200);
    command(cancelled, "cancel");

    // Then
    assertWaiting(resultResponse(student, onBarred));
    api.json(resultResponse(student, onCancelled), 404);
    for (val item : api.json(api.get(student, AttemptApi.MINE), 200).path("items")) {
      assertFalse(item.has("score"), item.toString());
    }
  }

  @Test
  void anotherPersonsResultIsNotFoundAndNeitherIsARunningPapers() throws Exception {
    // Given
    val round = assign(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"));
    val attempt = attempts.started(student, round);
    val classmate = api.student();
    api.join(teacher, classId, classmate);

    // When / Then
    api.json(resultResponse(student, attempt), 404);
    api.json(attempts.handIn(student, attempt, null), 200);
    api.json(resultResponse(classmate, attempt), 404);
    api.json(resultResponse(api.teacherWhoAlsoLearns(), attempt), 404);
    api.json(resultResponse(teacher, attempt), 403);
  }

  @Test
  void aPaperPastItsTimeIsGradedWhenItsResultIsRead() throws Exception {
    // Given
    val attempt =
        attempts.started(student, assign(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL")));
    api.json(attempts.save(student, attempt, rightAnswers(attempt)), 200);

    // When
    clock.advance(Duration.ofMinutes(31));
    val result = result(attempt);

    // Then
    assertEquals("CLOCK", result.path("handInKind").asString());
    assertEquals(7, result.path("score").asInt());
    assertEquals(7, result.path("answeredCount").asInt());
  }

  @Test
  void anOlderPaperIsReleasedByTheSameRuleAsOtherPapers() throws Exception {
    // Given
    val open = handedIn(assign(atOnce("PRACTICE", "FINAL", "NEVER", "NEVER", "NEVER")));
    val shut =
        handedIn(
            assign(
                with(
                    atOnce("EXAM", "FINAL", "NEVER", "NEVER", "NEVER"), "releaseAtHandIn", false)));
    forget(open);
    forget(shut);

    // When
    boolean more;
    do {
      more = scoreOlderAttempts.execute(RequestContext.system("test", clock));
    } while (more);

    // Then
    assertEquals(1, releases(open));
    assertEquals(0, releases(shut));
    assertEquals(7, result(open).path("score").asInt());
  }

  @Test
  void theTeacherSeesEachPapersScoreAndWhetherItIsReleased() throws Exception {
    // Given
    val released = assign(atOnce("PRACTICE", "FINAL", "NEVER", "NEVER", "NEVER"));
    val held =
        assign(with(atOnce("EXAM", "FINAL", "NEVER", "NEVER", "NEVER"), "releaseAtHandIn", false));
    handedIn(released);
    handedIn(held);

    // When
    val releasedRow = participant(released);
    val heldRow = participant(held);

    // Then
    assertEquals("RELEASED", releasedRow.path("paperStatus").asString());
    assertEquals("READY", heldRow.path("paperStatus").asString());
    assertEquals(7, heldRow.path("score").asInt());
    assertEquals(8, heldRow.path("maxScore").asInt());
    assertEquals("STUDENT", heldRow.path("handInKind").asString());
  }

  @Test
  void theAssignmentSaysBeforeStartingWhetherAResultCanOpenByItself() throws Exception {
    // Given
    val atOnce = assign(atOnce("EXAM", "CLOSED", "NEVER", "NEVER", "NEVER"));
    val never = assign(atOnce("PRACTICE", "NEVER", "NEVER", "NEVER", "NEVER"));
    val byTeacher =
        assign(
            with(atOnce("PRACTICE", "FINAL", "FINAL", "FINAL", "FINAL"), "releaseAtHandIn", false));

    // When / Then
    assertTrue(detail(atOnce).path("releaseAtHandIn").asBoolean(false));
    assertFalse(detail(never).path("releaseAtHandIn").asBoolean(true));
    assertFalse(detail(byTeacher).path("releaseAtHandIn").asBoolean(true));
    assertFalse(detail(atOnce).has("release"));
    assertFalse(detail(atOnce).has("threshold"));
  }

  private JsonNode detail(final JsonNode round) throws Exception {
    return api.json(api.get(student, AttemptApi.MINE + "/" + round.path("id").asString()), 200);
  }

  private static Map<String, Object> atOnce(
      final String mode,
      final String score,
      final String responses,
      final String answers,
      final String explanations) {
    return with(
        with(
            with(settings("Results " + mode, new String[0]), "mode", mode),
            "release",
            Map.of(
                "score", score,
                "responses", responses,
                "answers", answers,
                "explanations", explanations)),
        "releaseAtHandIn",
        true);
  }

  private JsonNode assign(final Map<String, Object> wanted) throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of(
                "questionSetId", examId, "settings", with(wanted, "classIds", List.of(classId)))),
        201);
  }

  /** A paper with every machine-marked question right and the essay left blank. */
  private JsonNode handedIn(final JsonNode round) throws Exception {
    val attempt = attempts.started(student, round);
    api.json(attempts.handIn(student, attempt, List.of(rightAnswers(attempt))), 200);
    return attempt;
  }

  private HttpResponse<String> resultResponse(final Person person, final JsonNode attempt)
      throws Exception {
    return api.get(person, AttemptApi.path(attempt) + "/result");
  }

  private JsonNode result(final JsonNode attempt) throws Exception {
    return api.json(resultResponse(student, attempt), 200);
  }

  private void assertWaiting(final HttpResponse<String> response) {
    val result = api.json(response, 200);
    assertEquals("WAITING", result.path("status").asString());
    assertFalse(result.has("sections"), response.body());
    for (val secret : SECRET_FIELDS) {
      assertFalse(response.body().contains(secret), secret);
    }
  }

  private static void assertNoPoints(final JsonNode result) {
    val questions = result.path("sections").path(0).path("questions");
    assertEquals(8, questions.size());
    for (val question : questions) {
      assertFalse(question.has("points"), question.toString());
    }
  }

  private static JsonNode question(final JsonNode result, final String prompt) {
    for (val question : result.path("sections").path(0).path("questions")) {
      if (question.path("prompt").asString().equals(prompt)) {
        return question;
      }
    }
    throw new AssertionError("No question " + prompt);
  }

  private static Set<String> fields(final JsonNode node) {
    return new TreeSet<>(node.propertyNames());
  }

  private JsonNode mine() throws Exception {
    return api.json(api.get(student, AttemptApi.MINE), 200).path("items").path(0);
  }

  private JsonNode participant(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants"), 200).path("items").path(0);
  }

  private void close(final JsonNode round) throws Exception {
    command(round, "close");
  }

  private void command(final JsonNode round, final String name) throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    api.json(
        api.command(teacher, path(round) + "/" + name, version, Map.of("reason", "Because")), 200);
  }

  private int releases(final JsonNode attempt) {
    return jdbc.sql("SELECT count(*) FROM exam_release WHERE attempt_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private void forget(final JsonNode attempt) {
    val id = Long.parseLong(attempt.path("id").asString());
    jdbc.sql("DELETE FROM exam_release WHERE attempt_id = ?").param(id).update();
    jdbc.sql(
            "DELETE FROM exam_grade_item WHERE grade_id IN"
                + " (SELECT id FROM exam_grade WHERE attempt_id = ?)")
        .param(id)
        .update();
    jdbc.sql("DELETE FROM exam_grade WHERE attempt_id = ?").param(id).update();
  }
}
