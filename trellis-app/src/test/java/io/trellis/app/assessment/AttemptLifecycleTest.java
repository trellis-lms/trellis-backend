package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.questionId;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** How a paper ends without its student: by the clock, the job or the teacher. */
@SecurityTestContext
@RequiredArgsConstructor
class AttemptLifecycleTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final SettleDueAttemptsUseCase settleDueAttempts;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAStudentAndAnExam() throws Exception {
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
  void aSaveIsTakenInTheGraceAndRefusedAfterItWithThePaperHandedInAtItsDeadline() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Grace", classId)));
    val id = questionId(attempt, "short");
    val deadline = Instant.parse(attempt.path("deadlineAt").asString());
    clock.advance(Duration.ofMinutes(30).plusSeconds(20));
    val inGrace = api.json(attempts.save(student, attempt, text(id, "late", 0)), 200);

    // When
    clock.advance(Duration.ofSeconds(11));
    val refused = api.json(attempts.save(student, attempt, text(id, "too late", 1)), 409);

    // Then
    assertEquals(deadline.toString(), inGrace.path("items").path(0).path("savedAt").asString());
    assertEquals("ATTEMPT_OVER", refused.path("code").asString());
    assertHandedIn(attempt, "CLOCK", deadline);
    val read = api.json(attempts.read(student, attempt), 200);
    assertEquals("late", read.path("answers").path(0).path("response").path("text").asString());
  }

  @Test
  void aHandInDuringTheGraceIsStampedWithTheDeadline() throws Exception {
    val attempt = attempts.started(student, assign(settings("Edge", classId)));
    clock.advance(Duration.ofMinutes(30).plusSeconds(10));

    val receipt = api.json(attempts.handIn(student, attempt, null), 200);

    assertEquals("STUDENT", receipt.path("kind").asString());
    assertEquals(attempt.path("deadlineAt").asString(), receipt.path("handedInAt").asString());
  }

  @Test
  void theJobHandsInAnAbandonedPaperAndLeavesTheOthersRunning() throws Exception {
    // Given
    val abandoned = attempts.started(student, assign(settings("Short", classId)));
    val open =
        attempts.started(student, assign(with(settings("Long", classId), "durationMinutes", 120)));
    clock.advance(Duration.ofMinutes(31));

    // When
    runJob();

    // Then
    assertHandedIn(abandoned, "CLOCK", Instant.parse(abandoned.path("deadlineAt").asString()));
    assertEquals("RUNNING", stored(open));
  }

  @Test
  void closingWithAPaperRunningNeedsAConfirmationAndHandsItIn() throws Exception {
    // Given
    val round = assign(settings("Close", classId));
    val attempt = attempts.started(student, round);
    api.json(command(round, "cancel", Map.of("reason", "Off")), 409);
    api.json(command(round, "close", Map.of("reason", "Bell")), 409);
    assertEquals("RUNNING", stored(attempt));

    // When
    clock.advance(Duration.ofMinutes(5));
    val closed =
        api.json(command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)), 200);

    // Then
    assertEquals(0, closed.path("takingCount").asInt());
    assertHandedIn(attempt, "TEACHER_CLOSED", clock.instant());
    assertEquals(
        "HANDED_IN",
        api.json(api.get(student, AttemptApi.MINE), 200)
            .path("items")
            .path(0)
            .path("status")
            .asString());
  }

  @Test
  void aRestrictedStudentsSaveIsRefusedAndWhatWasSavedStays() throws Exception {
    // Given
    val round = assign(settings("Barred", classId));
    val attempt = attempts.started(student, round);
    val id = questionId(attempt, "short");
    api.json(attempts.save(student, attempt, text(id, "mine", 0)), 200);
    restrict(round);

    // When
    val refused = api.json(attempts.save(student, attempt, text(id, "more", 1)), 409);
    val handIn = api.json(attempts.handIn(student, attempt, null), 409);

    // Then
    assertEquals("ATTEMPT_BLOCKED", refused.path("code").asString());
    assertEquals("ATTEMPT_BLOCKED", handIn.path("code").asString());
    clock.advance(Duration.ofMinutes(31));
    runJob();
    assertHandedIn(attempt, "CLOCK", Instant.parse(attempt.path("deadlineAt").asString()));
    assertEquals(
        "mine",
        api.json(attempts.read(student, attempt), 200)
            .path("answers")
            .path(0)
            .path("response")
            .path("text")
            .asString());
  }

  private void restrict(final JsonNode round) throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/restrict",
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Copying")),
        200);
  }

  private void runJob() {
    settleDueAttempts.execute(RequestContext.system("test", clock));
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private HttpResponse<String> command(final JsonNode round, final String name, final Object body)
      throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    return api.command(teacher, path(round) + "/" + name, version, body);
  }

  private String stored(final JsonNode attempt) {
    return jdbc.sql("SELECT state FROM exam_attempt WHERE id = ?")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(String.class)
        .single();
  }

  private void assertHandedIn(final JsonNode attempt, final String kind, final Instant at) {
    val row =
        jdbc.sql("SELECT hand_in_kind, handed_in_at FROM exam_attempt WHERE id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query()
            .singleRow();
    assertEquals(kind, row.get("hand_in_kind"));
    assertEquals(at, ((Timestamp) row.get("handed_in_at")).toInstant());
  }

  private static Map<String, Object> text(
      final String questionRevisionId, final String text, final long baseVersion) {
    return AttemptApi.answer(questionRevisionId, Map.of("text", text), baseVersion);
  }
}
