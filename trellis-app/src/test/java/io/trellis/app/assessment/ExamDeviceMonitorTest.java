package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** Who may watch exam device conflicts and locks, what they see, and how it pages. */
@SecurityTestContext
@RequiredArgsConstructor
class ExamDeviceMonitorTest {
  private static final String EVENTS = "/api/exam-devices/events";
  private static final String LOCKS = "/api/exam-devices/locks";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private RoundApi api;
  private Person teacher;
  private Person student;
  private Person other;
  private String classId;
  private String examId;
  private String laptop;

  @BeforeEach
  void anExamAndTwoStudentsOfOneClass() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    laptop = newDevice();
    teacher = api.teacher();
    student = api.student();
    other = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    api.join(teacher, classId, other);
    examId = api.createExam(teacher, "Sums");
  }

  @Test
  void aTeacherSeesOnlyTheirRoundsAndAnAdministratorEveryRound() throws Exception {
    // Given
    val round = assign("Midterm");
    val id = round.path("id").asString();
    api.json(start(student, round, laptop), 200);
    assertEquals(409, start(other, round, laptop).statusCode());
    val assessment = new AssessmentApi(http, identities, port);
    val stranger = assessment.teacher();
    val admin = assessment.person(RoleFixtures.ADMINISTRATOR_ROLE);

    // When & Then
    for (final String list : List.of(EVENTS, LOCKS)) {
      assertEquals(1, items(teacher, list + "?roundId=" + id).size());
      assertEquals(1, items(admin, list + "?roundId=" + id).size());
      assertEquals(0, items(stranger, list).size());
      assertEquals(0, items(stranger, list + "?round=Midterm").size());
      api.json(api.get(stranger, list + "?roundId=" + id), 404);
      api.json(api.get(student, list), 403);
      api.json(api.get(null, list), 401);
    }
    val event = items(teacher, EVENTS + "?roundId=" + id).get(0);
    assertEquals("DEVICE_IN_USE", event.path("kind").asString());
    assertEquals(other.id().toString(), event.path("studentId").asString());
    assertEquals("Alpha", event.path("classNames").get(0).asString());
    val lock = items(teacher, LOCKS + "?roundId=" + id).get(0);
    assertEquals("LOCKED", lock.path("state").asString());
    assertTrue(lock.path("recoverable").asBoolean());
    assertFalse(lock.path("personName").asString().isEmpty());
  }

  @Test
  void eventsOfOneInstantPageWithoutRepeatsOrGaps() throws Exception {
    // Given
    val round = assign("Busy");
    api.json(start(student, round, laptop), 200);
    for (int i = 0; i < 25; i++) {
      assertEquals(409, start(other, round, laptop).statusCode());
    }

    // When
    val seen = new ArrayList<String>();
    val base = EVENTS + "?first=10&roundId=" + round.path("id").asString();
    JsonNode page = api.json(api.get(teacher, base), 200);
    page.path("items").forEach(item -> seen.add(item.path("id").asString()));
    while (page.path("hasNext").asBoolean()) {
      page = api.json(api.get(teacher, base + "&after=" + page.path("nextCursor").asString()), 200);
      page.path("items").forEach(item -> seen.add(item.path("id").asString()));
    }

    // Then
    assertEquals(25, seen.size());
    assertEquals(25, new HashSet<>(seen).size());
    assertEquals(
        seen.stream().map(Long::parseLong).sorted((a, b) -> Long.compare(b, a)).toList(),
        seen.stream().map(Long::parseLong).toList());
    api.json(api.get(teacher, base + "&after=nonsense"), 400);
  }

  @Test
  void theFiltersCombine() throws Exception {
    // Given
    val round = assign("Filtered");
    val id = round.path("id").asString();
    val paper = api.json(start(student, round, laptop), 200);
    assertEquals(409, start(other, round, laptop).statusCode());
    clock.advance(Duration.ofMinutes(2));
    assertEquals(409, start(student, round, newDevice()).statusCode());
    assertEquals(204, recover(teacher, paper).statusCode());
    val base = EVENTS + "?roundId=" + id;
    val later = clock.instant().truncatedTo(ChronoUnit.MILLIS).minusSeconds(60);

    // When & Then
    assertEquals(3, items(teacher, base).size());
    assertEquals(1, items(teacher, base + "&kind=MISMATCH").size());
    assertEquals(2, items(teacher, base + "&from=" + later).size());
    assertEquals(1, items(teacher, base + "&to=" + later).size());
    val name = items(teacher, base + "&kind=DEVICE_IN_USE").get(0).path("personName").asString();
    val byName = base + "&person=" + name.replace(" ", "%20") + "&kind=DEVICE_IN_USE";
    assertFalse(items(teacher, byName).isEmpty());
    assertEquals(0, items(teacher, base + "&person=nobody-here").size());
    assertEquals(3, items(teacher, EVENTS + "?round=filter").size());
    assertEquals(0, items(teacher, EVENTS + "?round=%25").size());
    api.json(api.get(teacher, base + "&from=%2B999999999-01-01T00:00:00Z"), 400);
    val granted = items(teacher, base + "&kind=RECOVERY_GRANTED").get(0);
    assertEquals("The laptop broke", granted.path("reason").asString());
    assertTrue(granted.hasNonNull("actorName"));
    assertEquals(
        "RECOVERY_PENDING",
        items(teacher, LOCKS + "?roundId=" + id).get(0).path("state").asString());
  }

  @Test
  void aPaperThatCanNoLongerBeWrittenIsNoLock() throws Exception {
    // Given
    val round = assign("Closing");
    val locks = LOCKS + "?roundId=" + round.path("id").asString();
    val paper = api.json(start(student, round, laptop), 200);
    api.json(start(other, round, newDevice()), 200);
    assertEquals(2, items(teacher, locks).size());

    // When
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/restrict",
            Map.of("studentIds", List.of(other.id().toString()), "reason", "Shared lab")),
        200);

    // Then
    assertEquals(1, items(teacher, locks).size());
    api.json(send(student, "POST", AttemptApi.path(paper) + "/hand-in", laptop), 200);
    assertEquals(0, items(teacher, locks).size());
  }

  @Test
  void anExpiredPaperLeavesTheList() throws Exception {
    // Given
    val round = assign("Short");
    val locks = LOCKS + "?roundId=" + round.path("id").asString();
    api.json(start(student, round, laptop), 200);

    // When
    clock.advance(Duration.ofMinutes(31));

    // Then
    assertEquals(0, items(teacher, locks).size());
  }

  @Test
  void noListCarriesASessionOrADevice() throws Exception {
    // Given
    val round = assign("Secret");
    api.json(start(student, round, laptop), 200);
    assertEquals(409, start(other, round, laptop).statusCode());

    // When & Then
    for (final String list : List.of(EVENTS, LOCKS)) {
      val body = api.get(teacher, list + "?roundId=" + round.path("id").asString()).body();
      val lower = body.toLowerCase(java.util.Locale.ROOT);
      assertFalse(body.contains(laptop), body);
      for (final String word : List.of("devicehash", "device_hash", "sessionid", "token")) {
        assertFalse(lower.contains(word), body);
      }
      assertFalse(lower.matches(".*[0-9a-f]{64}.*"), body);
    }
  }

  private List<JsonNode> items(final Person person, final String target) throws Exception {
    val found = new ArrayList<JsonNode>();
    api.json(api.get(person, target), 200).path("items").forEach(found::add);
    return found;
  }

  private JsonNode assign(final String name) throws Exception {
    return api.json(
        api.post(
            teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings(name, classId))),
        201);
  }

  private HttpResponse<String> start(final Person person, final JsonNode round, final String device)
      throws Exception {
    return send(
        person, "POST", AttemptApi.MINE + "/" + round.path("id").asString() + "/attempts", device);
  }

  private HttpResponse<String> send(
      final Person person, final String method, final String target, final String device)
      throws Exception {
    return http.request(
        port, method, target, person.token(), null, Map.of(HttpHeaderNames.EXAM_DEVICE, device));
  }

  private HttpResponse<String> recover(final Person person, final JsonNode paper) throws Exception {
    return api.post(
        person,
        "/api/exam-attempts/" + paper.path("id").asString() + "/device-recovery",
        Map.of("reason", "The laptop broke"));
  }

  private static String newDevice() {
    return UUID.randomUUID().toString().replace("-", "");
  }
}
