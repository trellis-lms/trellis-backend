package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** A timed exam stays with one login and browser, and a browser with one person at a time. */
@SecurityTestContext
@RequiredArgsConstructor
class ExamDeviceLockTest {
  private static final String MISMATCH = "EXAM_ATTEMPT_DEVICE_MISMATCH";
  private static final String IN_USE = "EXAM_DEVICE_IN_USE";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private Person other;
  private String classId;
  private String examId;
  private String laptop;
  private String phone;

  @BeforeEach
  void anExamAndTwoStudentsOfOneClass() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    laptop = newDevice();
    phone = newDevice();
    teacher = api.teacher();
    student = api.student();
    other = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    api.join(teacher, classId, other);
    examId = api.createExam(teacher, "Sums");
  }

  @Test
  void anotherPersonCannotStartOnABusyDeviceUntilThePaperIsHandedIn() throws Exception {
    // Given
    val round = assign("Midterm");
    val paper = started(student, round, laptop);

    // When & Then: refused, and no paper is made.
    assertRefused(start(other, round, laptop), IN_USE);
    assertEquals(0, count("exam_attempt WHERE student_id = " + other.id()));
    assertEquals(1, count("exam_device_event WHERE kind = 'DEVICE_IN_USE'" + of(round)));

    // When & Then: the device is free once the first paper is handed in.
    api.json(send(student, "POST", paperPath(paper) + "/hand-in", laptop, null), 200);
    api.json(start(other, round, laptop), 200);
  }

  @Test
  void theDeviceIsFreeOnceTheDeadlinePasses() throws Exception {
    // Given
    val round = assign("Short");
    started(student, round, laptop);

    // When
    clock.advance(Duration.ofMinutes(31));

    // Then
    api.json(start(other, assign("Next"), laptop), 200);
  }

  @Test
  void aRestrictedPaperFreesTheDeviceAtOnceAndTakesItBackWhenRestored() throws Exception {
    // Given
    val round = assign("Lab");
    val paper = started(student, round, laptop);

    // When
    restrict(round, "restrict", student);

    // Then: looking at the restricted paper does not take the device back.
    api.json(send(student, "GET", paperPath(paper), laptop, null), 200);
    val next = started(other, round, laptop);

    // When & Then: restored, the paper waits for the device like anyone else.
    restrict(round, "restore", student);
    assertRefused(send(student, "GET", paperPath(paper), laptop, null), IN_USE);
    api.json(send(other, "POST", paperPath(next) + "/hand-in", laptop, null), 200);
    api.json(send(student, "GET", paperPath(paper), laptop, null), 200);
    assertRefused(start(other, assign("After"), laptop), IN_USE);
  }

  @Test
  void aVoidedPaperFreesTheDeviceAtOnce() throws Exception {
    // Given
    val round = assign("Lab");
    started(student, round, laptop);

    // When
    restrict(round, "invalidate", student);

    // Then
    assertEquals(1, count("exam_device_lock WHERE released_at IS NOT NULL" + holder(student)));
    api.json(start(other, round, laptop), 200);
  }

  @Test
  void aStudentRemovedFromTheClassNoLongerHoldsTheDevice() throws Exception {
    // Given
    val elsewhere = api.createClass(teacher, "Beta");
    api.join(teacher, elsewhere, other);
    started(student, assign("Lab"), laptop);
    val next = assign(settings("Other class", elsewhere));
    assertRefused(start(other, next, laptop), IN_USE);

    // When
    val removed =
        http.request(
            port,
            "DELETE",
            RoundApi.CLASSES + "/" + classId + "/members/" + student.id(),
            teacher.token(),
            null);

    // Then
    assertTrue(removed.statusCode() < 300, removed.body());
    api.json(start(other, next, laptop), 200);
  }

  @Test
  void theRoundsTeacherSeesWhichPaperIsStillBeingWritten() throws Exception {
    // Given
    val round = assign("Live list");
    val paper = started(student, round, laptop);
    val list = path(round) + "/participants";

    // When & Then: named for the running paper only.
    assertEquals(
        paper.path("id").asString(),
        seat(api.json(api.get(teacher, list), 200), student).path("runningAttemptId").asString());
    assertFalse(seat(api.json(api.get(teacher, list), 200), other).hasNonNull("runningAttemptId"));
    api.json(api.get(new AssessmentApi(http, identities, port).teacher(), list), 404);
    api.json(api.get(student, list), 403);

    // When & Then
    api.json(send(student, "POST", paperPath(paper) + "/hand-in", laptop, null), 200);
    assertFalse(
        seat(api.json(api.get(teacher, list), 200), student).hasNonNull("runningAttemptId"));
  }

  @Test
  void onlyOneOfTwoPeopleStartingAtOnceGetsTheDevice() throws Exception {
    // Given
    val round = assign("Race");
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int run = 0; run < 3; run++) {
        val device = newDevice();
        val first = api.student();
        val second = api.student();
        api.join(teacher, classId, first);
        api.join(teacher, classId, second);
        val go = new CountDownLatch(1);
        final List<Callable<Integer>> starts = new ArrayList<>();
        for (final Person who : List.of(first, second)) {
          starts.add(
              () -> {
                go.await();
                return start(who, round, device).statusCode();
              });
        }

        // When
        val running = starts.stream().map(pool::submit).toList();
        go.countDown();
        final List<Integer> statuses = new ArrayList<>();
        for (final Future<Integer> result : running) {
          statuses.add(result.get());
        }

        // Then
        assertEquals(List.of(200, 409), statuses.stream().sorted().toList());
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void anotherDeviceIsRefusedAndTheAnswersAndDeadlineStay() throws Exception {
    // Given
    val round = assign("Switch");
    val paper = started(student, round, laptop);
    api.json(save(student, paper, laptop, "A"), 200);

    // When & Then: nothing opens from another browser, or from one that sends no token.
    for (final String device : new String[] {phone, null, "short"}) {
      assertRefused(send(student, "GET", paperPath(paper), device, null), MISMATCH);
      assertRefused(save(student, paper, device, "B"), MISMATCH);
      assertRefused(send(student, "POST", paperPath(paper) + "/hand-in", device, null), MISMATCH);
      assertRefused(start(student, round, device), MISMATCH);
      assertRefused(
          send(student, "POST", paperPath(paper) + "/leaves", device, List.of(aLeave())), MISMATCH);
    }

    val back = api.json(send(student, "GET", paperPath(paper), laptop, null), 200);
    assertEquals("RUNNING", back.path("state").asString());
    assertEquals(paper.path("deadlineAt"), back.path("deadlineAt"));
    assertEquals(0, back.path("leaveCount").asInt());
    assertEquals(1, back.path("answers").size());
    assertEquals(1, back.path("answers").get(0).path("version").asInt());
    assertTrue(count("exam_device_event WHERE kind = 'MISMATCH'" + of(round)) >= 15);
  }

  @Test
  void theSameLoginComesBackToTheSameDeadline() throws Exception {
    // Given
    val round = assign("Reconnect");
    val paper = started(student, round, laptop);

    // When
    clock.advance(Duration.ofMinutes(10));
    val again = api.json(start(student, round, laptop), 200);

    // Then
    assertEquals(paper.path("id"), again.path("id"));
    assertEquals(paper.path("deadlineAt"), again.path("deadlineAt"));
    assertEquals(0, count("exam_device_event WHERE 1 = 1" + of(round)));
  }

  @Test
  void aNewLoginOnTheSameDeviceTakesThePaperOver() throws Exception {
    // Given
    val id = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalReader(id);
    val first = new Person(id, identities.signIn(id).access().raw());
    val second = new Person(id, identities.signIn(id).access().raw());
    api.join(teacher, classId, first);
    val round = assign("Sign in again");
    val paper = started(first, round, laptop);

    // When & Then: a new login elsewhere is a switch; on the same device it is not.
    assertRefused(send(second, "GET", paperPath(paper), phone, null), MISMATCH);
    val rebound = api.json(send(second, "GET", paperPath(paper), laptop, null), 200);
    assertEquals(paper.path("deadlineAt"), rebound.path("deadlineAt"));
    assertEquals(1, count("exam_device_event WHERE kind = 'SESSION_REBOUND'" + of(round)));
    assertEquals(1, audits("exam-attempt.rebound", paper));
  }

  @Test
  void aNewLoginWithNoKnownDeviceIsRefused() throws Exception {
    // Given
    val id = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalReader(id);
    val first = new Person(id, identities.signIn(id).access().raw());
    val second = new Person(id, identities.signIn(id).access().raw());
    api.join(teacher, classId, first);
    val paper = started(first, assign("No token"), null);

    // When & Then
    assertRefused(send(second, "GET", paperPath(paper), null, null), MISMATCH);
    api.json(send(first, "GET", paperPath(paper), null, null), 200);
  }

  @Test
  void theDeviceStaysHeldWhileThePersonHasAnotherPaperRunningOnIt() throws Exception {
    // Given
    val one = started(student, assign("One"), laptop);
    val two = started(student, assign("Two"), laptop);

    // When & Then
    api.json(send(student, "POST", paperPath(one) + "/hand-in", laptop, null), 200);
    assertRefused(start(other, assign("Three"), laptop), IN_USE);
    api.json(send(student, "POST", paperPath(two) + "/hand-in", laptop, null), 200);
    api.json(start(other, assign("Four"), laptop), 200);
  }

  @Test
  void anUntimedPaperIsBoundToNothing() throws Exception {
    // Given
    val untimed = with(settings("Homework", classId), "durationMinutes", null);
    val round = assign(untimed);
    val paper = started(student, round, laptop);

    // When & Then
    api.json(send(student, "GET", paperPath(paper), phone, null), 200);
    api.json(start(other, round, laptop), 200);
  }

  @Test
  void onlyAKeyedHashOfTheTokenIsStored() throws Exception {
    // Given
    val round = assign("Hashed");

    // When
    started(student, round, laptop);
    assertRefused(start(other, round, laptop), IN_USE);

    // Then
    val stored =
        jdbc.sql(
                "SELECT device_hash FROM exam_attempt_binding b JOIN exam_attempt a"
                    + " ON a.id = b.attempt_id WHERE a.student_id = :id")
            .param("id", student.id())
            .query(String.class)
            .single();
    assertEquals(64, stored.length());
    assertNotEquals(laptop, stored);
    for (final String table :
        List.of("exam_attempt_binding", "exam_device_lock", "exam_device_event")) {
      assertEquals(0, count(table + " t WHERE t::text LIKE '%" + laptop + "%'"));
    }
  }

  @Test
  void theTeacherOfTheRoundLetsThePaperMoveOnceKeepingAnswersAndDeadline() throws Exception {
    // Given
    val round = assign("Broken laptop");
    val paper = started(student, round, laptop);
    api.json(save(student, paper, laptop, "A"), 200);
    clock.advance(Duration.ofMinutes(5));

    // When
    assertEquals(204, recover(teacher, paper, "The laptop broke").statusCode());
    val moved = api.json(send(student, "GET", paperPath(paper), phone, null), 200);

    // Then
    assertEquals(paper.path("deadlineAt"), moved.path("deadlineAt"));
    assertEquals(1, moved.path("answers").size());
    assertRefused(send(student, "GET", paperPath(paper), laptop, null), MISMATCH);
    assertRefused(send(student, "GET", paperPath(paper), newDevice(), null), MISMATCH);
    api.json(start(other, round, laptop), 200);
    assertEquals(1, audits("exam-attempt.recovery-granted", paper));
    assertEquals(1, audits("exam-attempt.rebound", paper));
    assertEquals(
        "The laptop broke",
        jdbc.sql(
                "SELECT reason FROM exam_device_event WHERE kind = 'RECOVERY_GRANTED'"
                    + " AND actor_id = :actor AND attempt_id = :id")
            .param("actor", teacher.id())
            .param("id", Long.parseLong(paper.path("id").asString()))
            .query(String.class)
            .single());
  }

  @Test
  void recoveryNeedsTheRoundsTeacherOrTheAdministratorsPermissionAndAReason() throws Exception {
    // Given
    val paper = started(student, assign("Guarded"), laptop);
    val assessment = new AssessmentApi(http, identities, port);

    // When & Then
    api.json(recover(assessment.teacher(), paper, "Not mine"), 404);
    api.json(recover(student, paper, "Let me"), 403);
    api.json(recover(teacher, paper, "  "), 422);
    assertRefused(send(student, "GET", paperPath(paper), phone, null), MISMATCH);
    val admin = assessment.person(RoleFixtures.ADMINISTRATOR_ROLE);
    assertEquals(204, recover(admin, paper, "Support call").statusCode());
    api.json(send(student, "GET", paperPath(paper), phone, null), 200);
  }

  @Test
  void aRecoveryCannotLandOnSomeoneElsesBusyDevice() throws Exception {
    // Given
    val round = assign("Occupied");
    val paper = started(student, round, laptop);
    started(other, round, phone);
    assertEquals(204, recover(teacher, paper, "Move").statusCode());

    // When & Then: the recovery is kept for a free device.
    assertRefused(send(student, "GET", paperPath(paper), phone, null), IN_USE);
    api.json(send(student, "GET", paperPath(paper), newDevice(), null), 200);
  }

  @Test
  void aGuestIsHeldToTheirDeviceAndCannotUseABusyOne() throws Exception {
    // Given
    val round = assign("Open day");
    val code =
        api.json(api.put(teacher, path(round) + "/link", 0, Map.of("enabled", true)), 200)
            .path("code")
            .asString();
    val base = "/api/guest/exam-links/" + code;
    val key =
        api.json(
                http.request(port, "POST", base + "/guests", null, Map.of("name", "Mai Tran")), 201)
            .path("key")
            .asString();
    started(student, round, laptop);

    // When & Then
    assertRefused(guest("POST", base + "/attempts", key, laptop), IN_USE);
    val paper = api.json(guest("POST", base + "/attempts", key, phone), 200);
    val own = base + "/attempts/" + paper.path("id").asString();
    assertRefused(guest("GET", own, key, newDevice()), MISMATCH);
    assertRefused(guest("POST", own + "/hand-in", key, laptop), MISMATCH);
    assertRefused(start(other, round, phone), IN_USE);
    api.json(guest("POST", own + "/hand-in", key, phone), 200);
    api.json(start(other, round, phone), 200);
  }

  private void restrict(final JsonNode round, final String action, final Person who)
      throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/" + action,
            Map.of("studentIds", List.of(who.id().toString()), "reason", "Shared lab")),
        200);
  }

  private static JsonNode seat(final JsonNode page, final Person person) {
    for (final JsonNode item : page.path("items")) {
      if (item.path("studentId").asString().equals(person.id().toString())) {
        return item;
      }
    }
    throw new AssertionError("No seat of " + person.id());
  }

  private static String holder(final Person person) {
    return " AND student_id = " + person.id();
  }

  private static String newDevice() {
    return UUID.randomUUID().toString().replace("-", "");
  }

  private JsonNode assign(final String name) throws Exception {
    return assign(settings(name, classId));
  }

  private JsonNode assign(final Map<String, Object> roundSettings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", roundSettings)), 201);
  }

  private HttpResponse<String> send(
      final Person person,
      final String method,
      final String target,
      final String device,
      final Object body)
      throws Exception {
    final Map<String, String> headers = new HashMap<>();
    if (device != null) {
      headers.put(HttpHeaderNames.EXAM_DEVICE, device);
    }
    return http.request(port, method, target, person.token(), body, headers);
  }

  private HttpResponse<String> guest(
      final String method, final String target, final String key, final String device)
      throws Exception {
    return http.request(
        port,
        method,
        target,
        null,
        null,
        Map.of("X-Trellis-Guest-Key", key, HttpHeaderNames.EXAM_DEVICE, device));
  }

  private HttpResponse<String> start(final Person person, final JsonNode round, final String device)
      throws Exception {
    return send(
        person,
        "POST",
        AttemptApi.MINE + "/" + round.path("id").asString() + "/attempts",
        device,
        null);
  }

  private JsonNode started(final Person person, final JsonNode round, final String device)
      throws Exception {
    return api.json(start(person, round, device), 200);
  }

  private static String paperPath(final JsonNode paper) {
    return AttemptApi.path(paper);
  }

  private HttpResponse<String> save(
      final Person person, final JsonNode paper, final String device, final String option)
      throws Exception {
    val answer = AttemptApi.to(paper, "one", Map.of("optionIds", List.of(option)));
    return send(person, "PUT", paperPath(paper) + "/answers", device, List.of(answer));
  }

  private Map<String, Object> aLeave() {
    final Instant now = clock.instant();
    return Map.of(
        "clientEventId",
        UUID.randomUUID().toString(),
        "kind",
        "LEFT",
        "leftAt",
        now.toString(),
        "returnedAt",
        now.toString());
  }

  private HttpResponse<String> recover(
      final Person person, final JsonNode paper, final String reason) throws Exception {
    return api.post(
        person,
        "/api/exam-attempts/" + paper.path("id").asString() + "/device-recovery",
        Map.of("reason", reason));
  }

  private void assertRefused(final HttpResponse<String> response, final String code) {
    assertEquals(409, response.statusCode(), response.body());
    assertTrue(response.body().contains(code), response.body());
    assertFalse(response.body().contains(laptop), response.body());
  }

  private static String of(final JsonNode round) {
    return " AND round_id = " + round.path("id").asString();
  }

  private int count(final String from) {
    return jdbc.sql("SELECT count(*) FROM " + from).query(Integer.class).single();
  }

  private int audits(final String action, final JsonNode paper) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_event WHERE action = :action AND aggregate_id = :id")
        .param("action", action)
        .param("id", paper.path("id").asString())
        .query(Integer.class)
        .single();
  }
}
