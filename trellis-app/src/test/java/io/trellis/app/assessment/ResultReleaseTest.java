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
import io.trellis.common.time.MutableClock;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Releasing, releasing again, voiding, and what keeps a round from the archive. */
@SecurityTestContext
@RequiredArgsConstructor
class ResultReleaseTest {
  private static final String PAPERS = "/api/exam-attempts/";
  private static final String REMARK = "PRIVATE-REMARK";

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
  void aChangedScoreAndCommentStayHiddenUntilReleasedAgain() throws Exception {
    // Given
    val round = assign(false);
    val attempt = handedIn(round, student);
    score(attempt, 1, null, "0.5", "First");
    release(round, choice(student, attempt, 2));

    // When
    score(attempt, 2, "Read again", "1", REMARK);
    val before = resultResponse(attempt);
    val changed = row(round, student);
    val after = release(round, choice(student, attempt, 3));

    // Then
    assertEquals(
        0, new BigDecimal("7.5").compareTo(api.json(before, 200).path("score").decimalValue()));
    assertFalse(before.body().contains(REMARK), before.body());
    assertEquals("CHANGED", changed.path("paperStatus").asString());
    assertEquals("RELEASED", after.path("items").path(0).path("paperStatus").asString());
    val result = result(attempt);
    assertEquals(8, result.path("score").asInt());
    assertEquals(REMARK, question(result, "essay").path("feedback").asString());
    assertEquals(2, notices(attempt, "RESULT_RELEASED"));
  }

  @Test
  void releasingWhatIsAlreadyShownWritesNothing() throws Exception {
    // Given
    val round = assign(false);
    val attempt = handedIn(round, student);
    score(attempt, 1, null, "1", null);
    release(round, choice(student, attempt, 2));

    // When
    release(round, choice(student, attempt, 2));

    // Then
    assertEquals(1, releases(attempt));
    assertEquals(1, notices(attempt, "RESULT_RELEASED"));
    assertEquals(
        "Class A",
        jdbc.sql(
                "SELECT payload ->> 'context' FROM outbox_event WHERE aggregate_type ="
                    + " 'ExamAttempt' AND aggregate_id = ? AND payload ->> 'kind' ="
                    + " 'RESULT_RELEASED'")
            .param(attempt.path("id").asString())
            .query(String.class)
            .single());
  }

  @Test
  void aBatchWithOneWaitingOrStalePaperChangesNothing() throws Exception {
    // Given
    val round = assign(false);
    val classmate = api.student();
    val absent = api.student();
    api.join(teacher, classId, classmate);
    api.join(teacher, classId, absent);
    val ready = handedIn(round, student);
    val waiting = handedIn(round, classmate);
    score(ready, 1, null, "1", null);

    // When
    val refused =
        api.json(
            releaseResponse(
                round,
                choice(student, ready, 2),
                choice(classmate, waiting, 1),
                choice(absent, ready, 1)),
            422);
    val stale = releaseResponse(round, choice(student, ready, 1));

    // Then
    assertEquals(classmate.id().toString(), refused.path("waiting").path(0).asString());
    assertEquals(absent.id().toString(), refused.path("noPaper").path(0).asString());
    api.json(stale, 409);
    assertEquals(0, releases(ready));
  }

  @Test
  void onlyTheNewestPaperIsNamedAndTheEarlierMarkedOnesGoWithIt() throws Exception {
    // Given
    val round = assign(false);
    val first = handedIn(round, student);
    score(first, 1, null, "1", null);
    val second = attempts.started(student, round);
    api.json(attempts.handIn(student, second, null), 200);

    // When
    api.json(releaseResponse(round, choice(student, first, 2)), 409);
    release(round, choice(student, second, 1));

    // Then
    assertEquals(1, releases(first));
    assertEquals(1, releases(second));
    val item = mine();
    assertEquals(8, item.path("score").asInt());
    assertEquals(first.path("id").asString(), item.path("resultAttemptId").asString());
    assertEquals(second.path("id").asString(), item.path("lastHandedInAttemptId").asString());
    val row = row(round, student);
    assertEquals(second.path("id").asString(), row.path("attemptId").asString());
    assertEquals(first.path("id").asString(), row.path("openAttemptId").asString());
  }

  @Test
  void anEarlierPaperRegradedAfterItsReleaseGoesOutAgainWithTheNewest() throws Exception {
    // Given
    val round = assign(false);
    val first = handedIn(round, student);
    score(first, 1, null, "0", null);
    release(round, choice(student, first, 2));
    val second = handedIn(round, student);
    score(second, 1, null, "0", null);
    release(round, choice(student, second, 2));

    // When
    val regraded = score(first, 2, "Read again", "1", null);
    command(round, "close", 200);
    val refused = command(round, "archive", 409);
    release(round, choice(student, second, 2));

    // Then
    assertEquals("CHANGED", regraded.path("paperStatus").asString());
    assertEquals(1, refused.path("toRelease").asInt());
    assertEquals(8, result(first).path("score").asInt());
    assertEquals(2, notices(first, "RESULT_RELEASED"));
    assertEquals(1, notices(second, "RESULT_RELEASED"));
    command(round, "archive", 200);
  }

  @Test
  void theGradebookRowAgreesWithThePaperThroughMarkingReleaseAndVoiding() throws Exception {
    // Given
    val round = assign(false);
    val first = handedIn(round, student);
    assertRowAgrees(first, "TO_MARK");

    // When / Then
    score(first, 1, null, "1", null);
    assertRowAgrees(first, "READY");
    release(round, choice(student, first, 2));
    assertRowAgrees(first, "RELEASED");
    score(first, 2, "Again", "1", "Only a comment");
    assertRowAgrees(first, "RELEASED");
    score(first, 3, "Again", "0.5", null);
    assertRowAgrees(first, "CHANGED");

    val second = handedIn(round, student);
    assertRowAgrees(second, "TO_MARK");
    score(second, 1, null, "0", null);
    // The first one counts again, with its score not yet released.
    assertRowAgrees(first, "CHANGED");
    score(first, 4, "Again", "0", null);
    score(second, 2, "Again", "1", null);
    assertRowAgrees(second, "READY");
    release(round, choice(student, second, 3));
    assertRowAgrees(second, "RELEASED");
    score(second, 3, "Again", "0", null);
    // Both score the same, so the earlier one counts; only the other has changed.
    assertRowAgrees(first, "RELEASED");

    api.json(invalidate(teacher, round, "Copying"), 200);
    assertEquals(0, gradebook().size());
  }

  /** The row opens that paper and shows what the paper's own view says. */
  private void assertRowAgrees(final JsonNode attempt, final String status) throws Exception {
    val row = gradebook().path(0);
    val paper = api.json(api.get(teacher, PAPERS + row.path("attemptId").asString()), 200);
    assertEquals(attempt.path("id").asString(), row.path("attemptId").asString(), status);
    assertEquals(status, row.path("markingStatus").asString());
    assertEquals(status, paper.path("paperStatus").asString());
    if (status.equals("TO_MARK")) {
      assertTrue(row.path("score").isNull(), row.toString());
    } else {
      assertEquals(
          0, paper.path("score").decimalValue().compareTo(row.path("score").decimalValue()));
    }
    val participant = participantOf(attempt);
    assertEquals(row.path("attemptId").asString(), participant.path("openAttemptId").asString());
  }

  private JsonNode participantOf(final JsonNode attempt) throws Exception {
    val roundId =
        api.json(api.get(teacher, PAPERS + attempt.path("id").asString()), 200)
            .path("roundId")
            .asString();
    return api.json(api.get(teacher, ROUNDS + "/" + roundId + "/participants"), 200)
        .path("items")
        .path(0);
  }

  private JsonNode gradebook() throws Exception {
    return api.json(api.get(teacher, "/api/gradebook"), 200).path("items");
  }

  @Test
  void scoringTheLastEssayReleasesOnceByTheRoundsSetting() throws Exception {
    // Given
    val round = assign(true);
    val attempt = handedIn(round, student);
    assertEquals("WAITING", result(attempt).path("status").asString());

    // When
    val graded = score(attempt, 1, null, "0.5", null);
    val regraded = score(attempt, 2, "Again", "1", null);

    // Then
    assertEquals("RELEASED", graded.path("paperStatus").asString());
    assertEquals("CHANGED", regraded.path("paperStatus").asString());
    assertEquals(1, releases(attempt));
    assertEquals(1, notices(attempt, "RESULT_RELEASED"));
  }

  @Test
  void aVoidedStudentStopsWritingAndNothingOfTheirsCountsOrOpens() throws Exception {
    // Given
    val round = assign(true);
    val attempt = handedIn(round, student);
    score(attempt, 1, null, "1", REMARK);
    val running = attempts.started(student, round);

    // When
    api.json(invalidate(teacher, round, " "), 422);
    val rows = api.json(invalidate(teacher, round, "Copying"), 200);

    // Then
    api.json(invalidate(teacher, round, "Again"), 409);
    api.json(attempts.save(student, running, rightAnswers(running)), 409);
    api.json(attempts.handIn(student, running, null), 409);
    val row = rows.path("items").path(0);
    assertFalse(row.path("voidedAt").asString().isEmpty());
    assertTrue(row.path("paperStatus").isNull(), row.toString());
    assertTrue(row.path("score").isNull(), row.toString());
    val response = resultResponse(attempt);
    assertEquals("WAITING", api.json(response, 200).path("status").asString());
    assertFalse(response.body().contains(REMARK));
    assertTrue(mine().path("restricted").asBoolean());
    assertFalse(mine().has("score"));
    api.json(releaseResponse(round, choice(student, attempt, 2)), 422);
    api.json(gradeResponse(attempt, 2, "Again", "0", null), 409);
  }

  @Test
  void aClosedRoundIsArchivedOnlyWhenNothingWaits() throws Exception {
    // Given
    val round = assign(false);
    val attempt = handedIn(round, student);
    command(round, "close", 200);

    // When / Then
    val unmarked = command(round, "archive", 409);
    assertEquals("EXAM_ROUND_PAPERS_WAITING", unmarked.path("code").asString());
    assertEquals(1, unmarked.path("toMark").asInt());
    score(attempt, 1, null, "1", null);
    assertEquals(1, command(round, "archive", 409).path("toRelease").asInt());
    release(round, choice(student, attempt, 2));
    score(attempt, 2, "Again", "0", null);
    assertEquals(1, command(round, "archive", 409).path("toRelease").asInt());
    release(round, choice(student, attempt, 3));
    command(round, "archive", 200);
  }

  @Test
  void aRoundThatOpensNothingHasNothingToRelease() throws Exception {
    // Given
    val round = assign(false, "NEVER");
    val attempt = handedIn(round, student);
    score(attempt, 1, null, "1", null);

    // When / Then
    api.json(releaseResponse(round, choice(student, attempt, 2)), 422);
    command(round, "close", 200);
    command(round, "archive", 200);
  }

  @Test
  void onlyTheRoundsTeacherReleasesAndVoids() throws Exception {
    // Given
    val round = assign(false);
    val attempt = handedIn(round, student);
    val other = api.teacher();
    val body = Map.of("papers", List.of(choice(student, attempt, 1)));

    // When / Then
    api.json(api.post(other, path(round) + "/releases", body), 404);
    api.json(api.post(student, path(round) + "/releases", body), 403);
    api.json(invalidate(other, round, "No"), 404);
    api.json(invalidate(student, round, "No"), 403);
  }

  private JsonNode assign(final boolean releaseAtHandIn) throws Exception {
    return assign(releaseAtHandIn, "FINAL");
  }

  private JsonNode assign(final boolean releaseAtHandIn, final String rule) throws Exception {
    val wanted =
        with(
            with(
                with(
                    with(settings("Release", new String[0]), "classIds", List.of(classId)),
                    "release",
                    Map.of(
                        "score",
                        rule,
                        "responses",
                        rule,
                        "answers",
                        "NEVER",
                        "explanations",
                        "NEVER")),
                "releaseAtHandIn",
                releaseAtHandIn),
            "maxAttempts",
            3);
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  /** Every machine-marked question right and the essay answered: 7 of 8 before marking. */
  private JsonNode handedIn(final JsonNode round, final Person who) throws Exception {
    val attempt = attempts.started(who, round);
    val answers = new ArrayList<Object>(List.of(rightAnswers(attempt)));
    answers.add(to(attempt, "essay", Map.of("text", "Because")));
    api.json(attempts.handIn(who, attempt, answers), 200);
    return attempt;
  }

  private HttpResponse<String> gradeResponse(
      final JsonNode attempt,
      final int number,
      final String reason,
      final String points,
      final String feedback)
      throws Exception {
    final Map<String, Object> item = new HashMap<>();
    item.put("questionRevisionId", questionId(attempt, "essay"));
    item.put("points", new BigDecimal(points));
    item.put("feedback", feedback);
    final Map<String, Object> body = new HashMap<>();
    body.put("gradeNumber", number);
    body.put("items", List.of(item));
    body.put("reason", reason);
    return api.post(teacher, PAPERS + attempt.path("id").asString() + "/grades", body);
  }

  private JsonNode score(
      final JsonNode attempt,
      final int number,
      final String reason,
      final String points,
      final String feedback)
      throws Exception {
    return api.json(gradeResponse(attempt, number, reason, points, feedback), 200);
  }

  private static Map<String, Object> choice(
      final Person who, final JsonNode attempt, final int gradeNumber) {
    return Map.of(
        "studentId",
        who.id().toString(),
        "attemptId",
        attempt.path("id").asString(),
        "gradeNumber",
        gradeNumber);
  }

  private HttpResponse<String> releaseResponse(final JsonNode round, final Object... choices)
      throws Exception {
    return api.post(teacher, path(round) + "/releases", Map.of("papers", List.of(choices)));
  }

  private JsonNode release(final JsonNode round, final Object... choices) throws Exception {
    return api.json(releaseResponse(round, choices), 200);
  }

  private HttpResponse<String> invalidate(
      final Person who, final JsonNode round, final String reason) throws Exception {
    return api.post(
        who,
        path(round) + "/participants/invalidate",
        Map.of("studentIds", List.of(student.id().toString()), "reason", reason));
  }

  private JsonNode command(final JsonNode round, final String name, final int status)
      throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    return api.json(
        api.command(teacher, path(round) + "/" + name, version, Map.of("reason", "Because")),
        status);
  }

  private JsonNode row(final JsonNode round, final Person who) throws Exception {
    for (val item : api.json(api.get(teacher, path(round) + "/participants"), 200).path("items")) {
      if (item.path("studentId").asString().equals(who.id().toString())) {
        return item;
      }
    }
    throw new AssertionError("No row");
  }

  private HttpResponse<String> resultResponse(final JsonNode attempt) throws Exception {
    return api.get(student, AttemptApi.path(attempt) + "/result");
  }

  private JsonNode result(final JsonNode attempt) throws Exception {
    return api.json(resultResponse(attempt), 200);
  }

  private JsonNode mine() throws Exception {
    return api.json(api.get(student, AttemptApi.MINE), 200).path("items").path(0);
  }

  private static JsonNode question(final JsonNode result, final String prompt) {
    for (val question : result.path("sections").path(0).path("questions")) {
      if (question.path("prompt").asString().equals(prompt)) {
        return question;
      }
    }
    throw new AssertionError("No question " + prompt);
  }

  private int releases(final JsonNode attempt) {
    return jdbc.sql("SELECT count(*) FROM exam_release WHERE attempt_id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int notices(final JsonNode attempt, final String kind) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event WHERE aggregate_type = 'ExamAttempt'"
                + " AND aggregate_id = ? AND payload ->> 'kind' = ?")
        .param(attempt.path("id").asString())
        .param(kind)
        .query(Integer.class)
        .single();
  }
}
