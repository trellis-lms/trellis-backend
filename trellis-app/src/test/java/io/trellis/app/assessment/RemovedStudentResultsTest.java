package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.CLASSES;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** What a student who left or was removed from a class still reads of the papers they handed in. */
@SecurityTestContext
@RequiredArgsConstructor
class RemovedStudentResultsTest {
  private static final String RESULTS = "/api/me/results";
  private static final String HOME = "/api/home/learner";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private Person classmate;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithTwoStudentsAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classmate = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    api.join(teacher, classId, classmate);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void theHandedInPaperStaysReadableAndItsResultOpensOnlyWhenReleased() throws Exception {
    // Given: handed in, nothing released.
    val round = assign(with(settings("Held", classId), "releaseAtHandIn", false));
    val paper = handedIn(student, round);

    // When
    remove(student, classId);

    // Then
    assertEquals(200, attempts.read(student, paper).statusCode());
    val held = result(student, paper);
    assertEquals("WAITING", held.path("status").asString());
    assertTrue(held.path("score").isMissingNode(), held.toString());
    val waiting = results(student).path("items").path(0);
    assertEquals("WAITING", waiting.path("resultStatus").asString());
    assertTrue(waiting.path("score").isMissingNode(), waiting.toString());

    // And nothing else of the round or the class is theirs.
    assertEquals(0, work(student).size());
    assertEquals(404, attempts.save(student, paper).statusCode());
    assertEquals(404, attempts.handIn(student, paper, List.of()).statusCode());
    assertEquals(404, attempts.start(student, round).statusCode());
    assertEquals(404, assignment(student, round).statusCode());

    // When: the teacher releases afterwards.
    api.json(
        api.post(
            teacher,
            path(round) + "/releases",
            Map.of(
                "papers",
                List.of(
                    Map.of(
                        "studentId",
                        student.id().toString(),
                        "attemptId",
                        paper.path("id").asString(),
                        "gradeNumber",
                        1)))),
        200);

    // Then: the release reaches them, and so does the notice that links to the paper.
    assertEquals(0, result(student, paper).path("score").asInt());
    val released = results(student).path("items").path(0);
    assertEquals("RELEASED", released.path("resultStatus").asString());
    assertEquals(paper.path("id").asString(), released.path("attemptId").asString());
    assertEquals(1, releaseNotices(student, paper));
    val counts = api.json(api.get(student, RESULTS + "/counts"), 200);
    assertEquals(1, counts.path("handedIn").asInt());
    assertEquals(0, counts.path("waiting").asInt());
    val home = api.json(api.get(student, HOME), 200);
    assertTrue(home.toString().contains("Held"), home.toString());
  }

  @Test
  void someoneElsesPaperStaysUnknownToARemovedStudentAndToTheClassmate() throws Exception {
    // Given
    val round = assign(settings("Both", classId));
    val mine = handedIn(student, round);
    val theirs = handedIn(classmate, round);

    // When
    remove(student, classId);

    // Then
    assertEquals(404, attempts.read(student, theirs).statusCode());
    assertEquals(404, resultResponse(student, theirs).statusCode());
    assertEquals(404, attempts.read(classmate, mine).statusCode());
    assertEquals(404, resultResponse(classmate, mine).statusCode());
    assertEquals(200, resultResponse(student, mine).statusCode());
  }

  @Test
  void aLaterAttemptStillRunningIsNeitherReachedNorOfferedInTheResults() throws Exception {
    // Given: one paper handed in and a second one running.
    val round =
        assign(with(with(settings("Twice", classId), "mode", "PRACTICE"), "maxAttempts", 2));
    val first = handedIn(student, round);
    val second = attempts.started(student, round);

    // When
    remove(student, classId);

    // Then
    assertEquals(404, attempts.read(student, second).statusCode());
    assertEquals(404, resultResponse(student, second).statusCode());
    assertEquals(200, resultResponse(student, first).statusCode());
    val items = results(student).path("items");
    assertEquals(1, items.size());
    assertEquals(first.path("id").asString(), items.path(0).path("attemptId").asString());
    assertEquals(0, work(student).size());
  }

  @Test
  void addedAgainTheStudentSeesTheRoundAsBefore() throws Exception {
    // Given
    val round = assign(settings("Back", classId));
    val paper = handedIn(student, round);
    remove(student, classId);
    assertEquals(404, assignment(student, round).statusCode());

    // When
    api.join(teacher, classId, student);

    // Then
    assertEquals(200, assignment(student, round).statusCode());
    assertEquals(200, resultResponse(student, paper).statusCode());
    assertEquals("Class A", results(student).path("items").path(0).path("className").asString());
  }

  @Test
  void theRoundStaysWholeWhileAnotherClassOfItStillHoldsTheStudent() throws Exception {
    // Given
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, student);
    val round = assign(settings("Both", classId, other));
    val paper = handedIn(student, round);

    // When
    remove(student, classId);

    // Then
    assertEquals(200, assignment(student, round).statusCode());
    assertEquals("Class B", results(student).path("items").path(0).path("className").asString());

    // When
    remove(student, other);

    // Then
    assertEquals(404, assignment(student, round).statusCode());
    assertEquals(200, resultResponse(student, paper).statusCode());
  }

  @Test
  void aCancelledRoundStaysHiddenFromARemovedStudentToo() throws Exception {
    // Given
    val round = assign(settings("Gone", classId));
    val paper = handedIn(student, round);
    remove(student, classId);

    // When
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    api.json(
        api.command(teacher, path(round) + "/cancel", version, Map.of("reason", "Wrong exam")),
        200);

    // Then
    assertEquals(404, attempts.read(student, paper).statusCode());
    assertEquals(404, resultResponse(student, paper).statusCode());
    assertEquals(0, results(student).path("items").size());
    assertEquals(0, api.json(api.get(student, RESULTS + "/counts"), 200).path("handedIn").asInt());
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private JsonNode handedIn(final Person who, final JsonNode round) throws Exception {
    val paper = attempts.started(who, round);
    api.json(attempts.handIn(who, paper, List.of()), 200);
    return paper;
  }

  private void remove(final Person who, final String from) throws Exception {
    val path = CLASSES + "/" + from + "/members/" + who.id();
    assertEquals(204, http.request(port, "DELETE", path, teacher.token(), null).statusCode());
  }

  private HttpResponse<String> resultResponse(final Person who, final JsonNode paper)
      throws Exception {
    return api.get(who, AttemptApi.path(paper) + "/result");
  }

  private JsonNode result(final Person who, final JsonNode paper) throws Exception {
    return api.json(resultResponse(who, paper), 200);
  }

  private JsonNode results(final Person who) throws Exception {
    return api.json(api.get(who, RESULTS), 200);
  }

  private JsonNode work(final Person who) throws Exception {
    return api.json(api.get(who, AttemptApi.MINE), 200).path("items");
  }

  private HttpResponse<String> assignment(final Person who, final JsonNode round) throws Exception {
    return api.get(who, AttemptApi.MINE + "/" + round.path("id").asString());
  }

  private int releaseNotices(final Person who, final JsonNode paper) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event WHERE aggregate_type = 'ExamAttempt'"
                + " AND aggregate_id = ? AND payload ->> 'kind' = 'RESULT_RELEASED'"
                + " AND jsonb_exists(payload -> 'recipientIds', ?)")
        .param(paper.path("id").asString())
        .param(who.id().toString())
        .query(Integer.class)
        .single();
  }
}
