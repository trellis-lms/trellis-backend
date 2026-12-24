package io.trellis.app.assessment;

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
import io.trellis.assessment.application.round.usecase.scheduling.SettleDueRoundsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Assigning, opening, closing and the schedule, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class RoundLifecycleTest {
  private static final Map<String, Object> REASON = Map.of("reason", "Room change");

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final SettleDueRoundsUseCase settleDueRounds;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private Person teacher;
  private Person first;
  private Person second;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithTwoStudentsAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
    first = api.student();
    second = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, first);
    api.join(teacher, classId, second);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void assigningOpensAtOnceAndTellsEveryStudentOnce() throws Exception {
    // When
    val round = assign(settings("Now", classId));

    // Then
    assertEquals("OPEN", round.path("state").asString());
    assertEquals(List.of(recipients(first, second)), noticesOf(round));
  }

  @Test
  void aDraftTellsNobodyUntilItIsOpened() throws Exception {
    val round =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of("questionSetId", examId, "settings", settings("D", classId), "draft", true)),
            201);
    assertTrue(noticesOf(round).isEmpty());

    val opened = api.json(command(round, "open", round, null), 200);

    assertEquals("OPEN", opened.path("state").asString());
    assertEquals(1, noticesOf(round).size());
  }

  @Test
  void openingEarlyMovesTheOpeningTimeAndTheOldTimeSendsNothing() throws Exception {
    // Given
    val round = assign(window("Later"));
    assertEquals("SCHEDULED", round.path("state").asString());
    assertTrue(noticesOf(round).isEmpty());

    // When
    val opened = api.json(command(round, "open", round, null), 200);
    clock.advance(Duration.ofMinutes(11));
    runSchedule();

    // Then
    assertEquals(
        now().minus(Duration.ofMinutes(11)).toString(),
        opened.path("settings").path("opensAt").asString());
    assertEquals(1, noticesOf(round).size());
  }

  @RepeatedTest(5)
  void openingByHandAndByTheScheduleAtOnceOpensOnce() throws Exception {
    // Given
    val round = assign(window("Race"));
    clock.advance(Duration.ofMinutes(11));

    // When
    race(
        List.of(
            () -> {
              runSchedule();
              return null;
            },
            () -> command(round, "open", round, null)));
    runSchedule();

    // Then
    assertEquals("OPEN", read(round).path("state").asString());
    assertEquals(List.of(recipients(first, second)), noticesOf(round));
    assertEquals(1, eventsOf(round, "OPENED"));
  }

  @Test
  void aRoundPastClosingReadsClosedWithTheScheduleStopped() throws Exception {
    // Given
    val scheduled = assign(window("Missed"));
    val open = assign(with(settings("Open", classId), "closesAt", at(30)));

    // When
    clock.advance(Duration.ofMinutes(70));

    // Then
    assertEquals("CLOSED", read(scheduled).path("state").asString());
    assertEquals(2, api.json(api.get(teacher, ROUNDS + "?state=CLOSED"), 200).path("items").size());
    api.json(command(scheduled, "open", scheduled, null), 409);
    runSchedule();
    assertTrue(noticesOf(scheduled).isEmpty());
    assertEquals("CLOSED", stored(scheduled));
    assertEquals("CLOSED", read(open).path("state").asString());
  }

  @Test
  void closingWithPeopleOnThePaperNeedsAConfirmationAndCancellingIsRefused() throws Exception {
    // Given
    val round = assign(settings("Running", classId));
    started(round, first);

    // When
    val asked = api.json(command(round, "close", round, Map.of("reason", "Bell")), 409);
    val cancelled = api.json(command(round, "cancel", round, REASON), 409);
    val closed =
        api.json(
            command(round, "close", round, Map.of("reason", "Bell", "confirmRunning", true)), 200);

    // Then
    assertEquals("EXAM_ROUND_ATTEMPTS_RUNNING", asked.path("code").asString());
    assertEquals(1, asked.path("running").asInt());
    assertEquals("EXAM_ROUND_IN_USE", cancelled.path("code").asString());
    assertEquals("CLOSED", closed.path("state").asString());
    assertTrue(!closed.path("closedAt").isNull());
  }

  @Test
  void anEarlyCloseReportsWhenItStoppedAndKeepsThePlannedTime() throws Exception {
    // Given
    val round = assign(with(settings("Early", classId), "closesAt", at(60)));
    val planned = read(round).path("settings").path("closesAt").asString();

    // When
    clock.advance(Duration.ofMinutes(5));
    val closed = api.json(command(round, "close", read(round), REASON), 200);
    val listed = api.json(api.get(teacher, ROUNDS), 200).path("items").path(0);

    // Then
    assertEquals(now().toString(), closed.path("closedAt").asString());
    assertEquals(now().toString(), listed.path("closedAt").asString());
    assertEquals(planned, listed.path("closesAt").asString());
  }

  @Test
  void anOpenRoundWithoutTimesCanBeGivenAClosingTime() throws Exception {
    // Given
    val round = assign(settings("Endless", classId));
    val published = read(round).path("publishedAt").asString();
    clock.advance(Duration.ofMinutes(5));
    val past = with(settings("Endless", classId), "closesAt", at(-1));
    api.json(api.put(teacher, path(round), version(read(round)), Map.of("settings", past)), 422);

    // When
    val closing = with(settings("Endless", classId), "closesAt", at(30));
    val saved =
        api.json(
            api.put(teacher, path(round), version(read(round)), Map.of("settings", closing)), 200);

    // Then
    assertEquals("OPEN", saved.path("state").asString());
    assertEquals(published, saved.path("settings").path("opensAt").asString());
    assertEquals(at(30), saved.path("settings").path("closesAt").asString());
    val later = with(with(closing, "opensAt", published), "closesAt", at(90));
    api.json(api.put(teacher, path(round), version(saved), Map.of("settings", later)), 200);
    clock.advance(Duration.ofMinutes(91));
    assertEquals("CLOSED", read(round).path("state").asString());
  }

  @Test
  void aStartedRoundKeepsItsRulesAndAsksWhyForAnyEdit() throws Exception {
    // Given
    val round = assign(settings("Started", classId));
    started(round, first);
    val renamed = settings("Renamed", classId);

    // When / Then
    api.json(api.put(teacher, path(round), version(round), Map.of("settings", renamed)), 422);
    val locked =
        api.json(
            api.put(
                teacher,
                path(round),
                version(round),
                Map.of("settings", with(renamed, "durationMinutes", 45), "reason", "Longer")),
            409);
    assertEquals("durationMinutes", locked.path("fields").path(0).asString());
    val saved =
        api.json(
            api.put(
                teacher,
                path(round),
                version(round),
                Map.of("settings", renamed, "reason", "Typo")),
            200);
    assertEquals("Renamed", saved.path("settings").path("name").asString());
  }

  @Test
  void theAudienceIsFixedOnceOpen() throws Exception {
    val round = assign(settings("Open", classId));
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, first);

    api.json(
        api.put(
            teacher,
            path(round),
            version(round),
            Map.of("settings", settings("Open", classId, other))),
        409);
  }

  @Test
  void onlyAClosedRoundIsArchivedAndReasonsAreRequired() throws Exception {
    // Given
    val round = assign(settings("Life", classId));
    api.json(command(round, "archive", round, REASON), 409);
    api.json(command(round, "close", round, Map.of("reason", "  ")), 422);
    val closed = api.json(command(round, "close", round, REASON), 200);

    // When
    api.json(command(round, "cancel", closed, REASON), 409);
    val archived = api.json(command(round, "archive", closed, REASON), 200);

    // Then
    assertEquals("ARCHIVED", archived.path("state").asString());
    api.json(command(round, "close", round, REASON), 412);
  }

  @Test
  void commandsOnAnotherTeachersRoundAreNotFound() throws Exception {
    val round = assign(settings("Mine", classId));
    val stranger = api.teacher();

    for (val name : List.of("open", "close", "cancel", "archive")) {
      api.json(api.command(stranger, path(round) + "/" + name, 2, REASON), 404);
    }
  }

  @Test
  void anArchivedClassTakesNoRound() throws Exception {
    api.json(api.command(teacher, RoundApi.CLASSES + "/" + classId + "/archive", 1, null), 200);

    api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", settings("Gone", classId))),
        409);
  }

  private java.time.Instant now() {
    return clock.instant();
  }

  private String at(final int minutes) {
    return now().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  /** Opens in ten minutes and closes in an hour. */
  private Map<String, Object> window(final String name) {
    return with(with(settings(name, classId), "opensAt", at(10)), "closesAt", at(60));
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    Map<String, Object> wanted = settings;
    if (wanted.containsKey("closesAt") && !wanted.containsKey("opensAt")) {
      wanted = with(wanted, "opensAt", at(0));
    }
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private JsonNode read(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round)), 200);
  }

  private static long version(final JsonNode round) {
    return round.path("version").asLong();
  }

  private HttpResponse<String> command(
      final JsonNode round, final String name, final JsonNode atVersionOf, final Object body)
      throws Exception {
    return api.command(teacher, path(round) + "/" + name, version(atVersionOf), body);
  }

  private void runSchedule() {
    settleDueRounds.execute(RequestContext.system("round-test", clock));
  }

  private void started(final JsonNode round, final Person student) {
    jdbc.sql(
            """
            INSERT INTO exam_round_participant (round_id, student_id, started_at, created_at)
            VALUES (:round, :student, now(), now())
            """)
        .param("round", Long.valueOf(round.path("id").asString()))
        .param("student", student.id())
        .update();
  }

  private String stored(final JsonNode round) {
    return jdbc.sql("SELECT state FROM exam_round WHERE id = :id")
        .param("id", Long.valueOf(round.path("id").asString()))
        .query(String.class)
        .single();
  }

  private long eventsOf(final JsonNode round, final String action) {
    return jdbc.sql(
            "SELECT count(*) FROM exam_round_event WHERE round_id = :id AND action = :action")
        .param("id", Long.valueOf(round.path("id").asString()))
        .param("action", action)
        .query(Long.class)
        .single();
  }

  private static List<String> recipients(final Person... students) {
    val ids = new ArrayList<String>();
    for (val student : students) {
      ids.add(student.id().toString());
    }
    ids.sort(null);
    return ids;
  }

  /** The recipients of each opening notice of the round, sorted. */
  private List<List<String>> noticesOf(final JsonNode round) {
    return jdbc
        .sql(
            """
            SELECT string_agg(r.id, ',' ORDER BY r.id)
              FROM outbox_event e
             CROSS JOIN LATERAL jsonb_array_elements_text(
                   e.payload -> 'recipientIds') AS r(id)
             WHERE e.aggregate_type = 'ExamRound' AND e.aggregate_id = :id
             GROUP BY e.id
            """)
        .param("id", round.path("id").asString())
        .query(String.class)
        .list()
        .stream()
        .map(ids -> List.of(ids.split(",")))
        .toList();
  }

  private static void race(final List<Callable<Object>> racers) throws Exception {
    val start = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(racers.size())) {
      val results = new ArrayList<Future<Object>>();
      for (val racer : racers) {
        results.add(
            pool.submit(
                () -> {
                  start.await();
                  return racer.call();
                }));
      }
      start.countDown();
      for (val result : results) {
        result.get();
      }
    }
  }
}
