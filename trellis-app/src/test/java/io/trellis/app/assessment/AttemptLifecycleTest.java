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
import io.trellis.assessment.application.attempt.usecase.ClearAttemptAddressesUseCase;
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
  private final ClearAttemptAddressesUseCase clearAddresses;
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
  void aHandInAtTheDeadlineOrInTheGraceIsTheClocksAtTheDeadline() throws Exception {
    // Given
    val onTime = attempts.started(student, assign(settings("Edge", classId)));
    val late = attempts.started(student, assign(settings("Grace", classId)));
    val deadline = Instant.parse(onTime.path("deadlineAt").asString());

    // When
    clock.advance(Duration.ofMinutes(30));
    val atDeadline = api.json(attempts.handIn(student, onTime, null), 200);
    clock.advance(Duration.ofSeconds(10));
    val inGrace = api.json(attempts.handIn(student, late, null), 200);

    // Then
    for (val receipt : List.of(atDeadline, inGrace)) {
      assertEquals("CLOCK", receipt.path("kind").asString());
      assertEquals(deadline.toString(), receipt.path("handedInAt").asString());
    }
    assertHandedIn(onTime, "CLOCK", deadline);
    assertHandedIn(late, "CLOCK", deadline);
  }

  @Test
  void aHandInAfterTheGraceTakesNoneOfTheAnswersItCarries() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Too late", classId)));
    val id = questionId(attempt, "short");
    val deadline = Instant.parse(attempt.path("deadlineAt").asString());
    api.json(attempts.save(student, attempt, text(id, "in time", 0)), 200);
    clock.advance(Duration.ofMinutes(30).plusSeconds(31));

    // When
    val receipt =
        api.json(attempts.handIn(student, attempt, List.of(text(id, "after the grace", 1))), 200);

    // Then
    assertEquals("CLOCK", receipt.path("kind").asString());
    assertHandedIn(attempt, "CLOCK", deadline);
    assertEquals(
        "in time",
        api.json(attempts.read(student, attempt), 200)
            .path("answers")
            .path(0)
            .path("response")
            .path("text")
            .asString());
  }

  @Test
  void anOverduePaperNotYetStoredIsListedAsTheClocksAtItsDeadline() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Unstored", classId)));
    clock.advance(Duration.ofMinutes(31));

    // When
    val item = api.json(api.get(student, AttemptApi.MINE), 200).path("items").path(0);

    // Then
    assertEquals("RUNNING", stored(attempt));
    assertEquals("CLOCK", item.path("lastHandInKind").asString());
    assertEquals(attempt.path("deadlineAt").asString(), item.path("lastHandedInAt").asString());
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

  @Test
  void aResentLeaveCountsOnceAndTheLimitHandsThePaperIn() throws Exception {
    // Given
    val attempt =
        attempts.started(student, assign(with(settings("Leaves", classId), "leaveLimit", 2)));
    val first = leave("one", "LEFT");

    // When
    api.json(attempts.leave(student, attempt, first), 200);
    val resent = api.json(attempts.leave(student, attempt, first), 200);
    val fullScreen =
        api.json(attempts.leave(student, attempt, leave("two", "FULL_SCREEN_LEFT")), 200);
    val last = api.json(attempts.leave(student, attempt, leave("three", "LEFT")), 200);

    // Then
    assertEquals(1, resent.path("leaveCount").asInt());
    assertEquals(1, fullScreen.path("leaveCount").asInt());
    assertEquals("HANDED_IN", last.path("state").asString());
    assertEquals("LEAVE_LIMIT", last.path("handInKind").asString());
    assertHandedIn(attempt, "LEAVE_LIMIT", clock.instant());
    val after = api.json(attempts.leave(student, attempt, leave("four", "LEFT")), 200);
    assertEquals(2, after.path("leaveCount").asInt());
    assertEquals(4, leavesOf(attempt));
  }

  @Test
  void leavingFullScreenCountsWhenTheRoundRequiresIt() throws Exception {
    val attempt =
        attempts.started(
            student, assign(with(settings("Full", classId), "requireFullScreen", true)));

    val state = api.json(attempts.leave(student, attempt, leave("one", "FULL_SCREEN_LEFT")), 200);

    assertEquals(1, state.path("leaveCount").asInt());
  }

  @Test
  void theAddressIsForgottenTwelveMonthsAfterTheRoundClosed() throws Exception {
    // Given
    val round = assign(settings("Old", classId));
    val attempt = attempts.started(student, round);
    api.json(command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)), 200);

    // When
    clock.advance(Duration.ofDays(360));
    clearAddresses.execute(RequestContext.system("test", clock));
    val kept = addressesOf(attempt);
    clock.advance(Duration.ofDays(10));
    clearAddresses.execute(RequestContext.system("test", clock));

    // Then
    assertEquals(1, kept);
    assertEquals(0, addressesOf(attempt));
  }

  private int addressesOf(final JsonNode attempt) {
    return jdbc.sql(
            "SELECT count(*) FROM exam_attempt_event"
                + " WHERE attempt_id = ? AND client_address IS NOT NULL")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int leavesOf(final JsonNode attempt) {
    return jdbc.sql(
            "SELECT count(*) FROM exam_attempt_event"
                + " WHERE attempt_id = ? AND client_event_id IS NOT NULL")
        .param(Long.parseLong(attempt.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private Map<String, Object> leave(final String id, final String kind) {
    return Map.of("clientEventId", id, "kind", kind, "leftAt", clock.instant().toString());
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
