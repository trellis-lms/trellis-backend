package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/** A round's public link and the signed-in people who take the round through it. */
@SecurityTestContext
@RequiredArgsConstructor
class ExamLinkTest {
  private static final String LINKS = "/api/me/exam-links/";
  private static final String GRADEBOOK = "/api/gradebook";
  private static final String UNKNOWN_CODE = "ZZZZZZ";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final PlatformTransactionManager transactions;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private Person stranger;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithOneStudentAndAStranger() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    stranger = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    examId = api.createExam(teacher, "Fractions");
  }

  @Test
  void theOwnerSwitchesAndReplacesTheLinkAndTheRoundStaysAsItWas() throws Exception {
    // Given
    val round = assign(settings("Open day", classId));
    assertCode(404, "EXAM_LINK_NOT_FOUND", api.get(teacher, link(round)));
    assertCode(404, "EXAM_LINK_NOT_FOUND", replace(teacher, round, null));

    // When & Then: on, off and on again keep the code, and asking twice changes nothing.
    val code = switched(round, true);
    assertTrue(code.matches("[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{6}"), code);
    assertEquals(code, switched(round, true));
    assertEquals(code, switched(round, false));
    assertEquals(code, switched(round, false));
    assertEquals(code, switched(round, true));

    // When & Then: replacing gives another code, once per key, and keeps on or off.
    val next = api.json(replace(teacher, round, "replace-1"), 200);
    assertNotEquals(code, next.path("code").asString());
    assertTrue(next.path("enabled").asBoolean());
    assertEquals(next, api.json(replace(teacher, round, "replace-1"), 200));
    switched(round, false);
    val third = api.json(replace(teacher, round, null), 200);
    assertTrue(!third.path("enabled").asBoolean());
    assertEquals(third, api.json(api.get(teacher, link(round)), 200));
    assertEquals(3, linkRows(round, "TRUE"));
    assertEquals(1, linkRows(round, "retired_at IS NULL"));
    assertEquals(
        round.path("version").asLong(),
        api.json(api.get(teacher, path(round)), 200).path("version").asLong());
    assertEquals(
        List.of(
            "LINK_ENABLED",
            "LINK_DISABLED",
            "LINK_ENABLED",
            "LINK_REPLACED",
            "LINK_DISABLED",
            "LINK_REPLACED"),
        jdbc.sql(
                "SELECT action FROM exam_round_event WHERE round_id = :id AND action LIKE 'LINK%'"
                    + " ORDER BY id")
            .param("id", id(round))
            .query(String.class)
            .list());

    // When & Then: nobody else reads or changes it.
    val other = api.teacher();
    assertCode(404, "EXAM_ROUND_NOT_FOUND", api.get(other, link(round)));
    assertCode(404, "EXAM_ROUND_NOT_FOUND", api.put(other, link(round), 0, on(true)));
    assertCode(404, "EXAM_ROUND_NOT_FOUND", replace(other, round, null));
    for (val person : List.of(student, stranger)) {
      assertEquals(403, api.get(person, link(round)).statusCode());
      assertEquals(403, api.put(person, link(round), 0, on(true)).statusCode());
      assertEquals(403, replace(person, round, null).statusCode());
    }
    assertEquals(401, anonymous("GET", link(round), null).statusCode());
    assertEquals(401, anonymous("PUT", link(round), on(true)).statusCode());
    assertEquals(401, anonymous("POST", link(round) + "/replacement", null).statusCode());

    // When & Then: a closed round keeps its link readable and unchanged.
    api.json(
        api.command(
            teacher,
            path(round) + "/close",
            round.path("version").asLong(),
            Map.of("reason", "Done")),
        200);
    assertCode(409, "EXAM_ROUND_STATE", api.put(teacher, link(round), 0, on(true)));
    assertCode(409, "EXAM_ROUND_STATE", replace(teacher, round, null));
    assertEquals(third, api.json(api.get(teacher, link(round)), 200));
  }

  @Test
  void everyDeadLinkAnswersANewPersonTheSame() throws Exception {
    // Given: a replaced code and a current one that is off.
    val round = assign(settings("Open day", classId));
    val retired = switched(round, true);
    val off = api.json(replace(teacher, round, null), 200).path("code").asString();
    switched(round, false);

    // When & Then
    val answers = new ArrayList<String>();
    for (val code : List.of(UNKNOWN_CODE, "no-such-code", retired, off)) {
      for (val response : List.of(open(stranger, code), start(stranger, code))) {
        val problem = api.json(response, 404);
        answers.add(
            problem.path("code").asString()
                + "|"
                + problem.path("title").asString()
                + "|"
                + problem.path("detail").asString());
      }
    }
    assertEquals(1, Set.copyOf(answers).size(), answers.toString());
    assertTrue(answers.getFirst().startsWith("EXAM_LINK_NOT_FOUND|"), answers.getFirst());
    assertEquals(0, seats(round));

    // When & Then: the owner and whoever has a seat still open the round with them.
    assertEquals("OWNER", api.json(open(teacher, retired), 200).path("viewer").asString());
    assertEquals("SEATED", api.json(open(student, off), 200).path("viewer").asString());
    api.json(start(student, retired), 200);
  }

  @Test
  void theSummaryFollowsTheRoundAndShowsNothingOfTheExam() throws Exception {
    // Given: a draft with times.
    val draft =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of(
                    "questionSetId",
                    examId,
                    "draft",
                    true,
                    "settings",
                    timed("Later", Duration.ofDays(1)))),
            201);
    val draftCode = switched(draft, true);

    // When & Then: no time, no id, no seat for anyone but the owner.
    val early = api.json(open(student, draftCode.toLowerCase()), 200);
    assertEquals("NOT_YET", early.path("state").asString());
    assertEquals("NEW", early.path("viewer").asString());
    assertTrue(early.path("opensAt").isNull());
    assertTrue(early.path("roundId").isNull());
    assertTrue(early.path("assignment").isNull());
    assertTrue(!early.path("requireFullScreen").asBoolean());
    assertTrue(early.path("leaveLimit").isNull());
    assertTrue(!early.path("releaseAtHandIn").asBoolean());
    assertCode(409, "EXAM_ROUND_STATE", start(stranger, draftCode));
    assertEquals(0, seats(draft));

    // When & Then: a scheduled round says when it opens.
    val scheduled = assign(timed("Soon", Duration.ofHours(2)));
    val soonCode = switched(scheduled, true);
    val soon = api.json(open(stranger, soonCode), 200);
    assertEquals("NOT_YET", soon.path("state").asString());
    assertEquals(
        clock.instant().plus(Duration.ofHours(2)).toString(), soon.path("opensAt").asString());

    // When & Then: an open one, with exactly these fields.
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    val summary = api.json(open(stranger, code.substring(0, 3) + "-" + code.substring(3)), 200);
    assertEquals(
        Set.of(
            "state",
            "viewer",
            "roundId",
            "title",
            "teacherName",
            "opensAt",
            "closesAt",
            "durationMinutes",
            "maxAttempts",
            "questionCount",
            "requireFullScreen",
            "leaveLimit",
            "releaseAtHandIn",
            "assignment"),
        summary.propertyNames().stream().collect(Collectors.toSet()));
    assertEquals("OPEN", summary.path("state").asString());
    assertEquals("Open day", summary.path("title").asString());
    assertEquals(2, summary.path("questionCount").asInt());
    assertEquals(30, summary.path("durationMinutes").asInt());
    assertEquals(2, summary.path("maxAttempts").asInt());

    // When & Then: the rules a person accepts by starting are told in every state.
    val strict =
        assign(
            with(
                with(
                    with(timed("Strict", Duration.ofHours(1)), "requireFullScreen", true),
                    "leaveLimit",
                    3),
                "releaseAtHandIn",
                true));
    val rules = api.json(open(stranger, switched(strict, true)), 200);
    assertEquals("NOT_YET", rules.path("state").asString());
    assertTrue(rules.path("requireFullScreen").asBoolean());
    assertEquals(3, rules.path("leaveLimit").asInt());
    assertTrue(rules.path("releaseAtHandIn").asBoolean());

    // When & Then: closed to a new person.
    api.json(
        api.command(
            teacher,
            path(round) + "/close",
            round.path("version").asLong(),
            Map.of("reason", "Done")),
        200);
    assertEquals("CLOSED", api.json(open(stranger, code), 200).path("state").asString());
    assertCode(409, "EXAM_ROUND_STATE", start(stranger, code));

    // When & Then: nobody signed out gets in, and a teacher may look but not take it.
    assertEquals(401, anonymous("GET", LINKS + code, null).statusCode());
    assertEquals(401, anonymous("POST", LINKS + code + "/attempts", null).statusCode());
    val other = api.teacher();
    assertEquals("NEW", api.json(open(other, code), 200).path("viewer").asString());
    assertEquals(403, start(other, code).statusCode());
  }

  @Test
  void aStrangerTakesAWholeRoundThroughTheLink() throws Exception {
    // Given
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    // They are in another class of the same teacher, which did not get the round.
    val otherClass = api.createClass(teacher, "Beta");
    api.join(teacher, otherClass, stranger);

    // When: they start, answer and hand in as any student.
    val paper = api.json(start(stranger, code), 200);
    api.json(attempts.handIn(stranger, paper, List.of(right(paper, "one"))), 200);

    // Then: the round is theirs, in no class.
    val item = assignment(stranger, round);
    assertTrue(item.path("classId").isNull());
    assertTrue(item.path("canStart").asBoolean());
    assertEquals(1, item.path("attemptsUsed").asInt());
    api.json(api.get(stranger, AttemptApi.MINE + "/" + id(round)), 200);
    val seen = api.json(open(stranger, code), 200);
    assertEquals("SEATED", seen.path("viewer").asString());
    assertEquals(round.path("id").asString(), seen.path("roundId").asString());
    assertEquals(item, seen.path("assignment"));
    assertEquals(1, classPlacesOf(stranger));

    // Then: the teacher sees a link seat that can be reached.
    val rows = participants(round);
    val linked = rowOf(rows, stranger);
    assertEquals("LINK", linked.path("entry").asString());
    assertTrue(linked.path("reachable").asBoolean());
    assertTrue(linked.path("classIds").isEmpty());
    assertEquals("AUDIENCE", rowOf(rows, student).path("entry").asString());
    assertEquals(2, api.json(api.get(teacher, path(round)), 200).path("participantCount").asInt());

    // Then: in the gradebook beside the class, but in no class filter or class figure.
    assertEquals(2, gradebook("?roundId=" + id(round)).size());
    assertEquals(1, gradebook("?classId=" + classId).size());
    assertEquals(0, gradebook("?classId=" + otherClass).size());
    assertEquals(
        0,
        api.json(api.get(teacher, GRADEBOOK + "/figures?classId=" + otherClass), 200)
            .path("rows")
            .asInt());

    // Then: reminders go to the audience only, though a link seat still has work open.
    val writing = api.student();
    api.json(start(writing, code), 200);
    val reminded = api.json(remind(round, writing.id().toString(), student.id().toString()), 201);
    assertEquals(1, reminded.path("recipientCount").asInt(), reminded.toString());
    assertCode(422, "EXAM_ROUND_INVALID", remind(round, writing.id().toString()));

    // When & Then: the released result is theirs to read.
    api.json(
        api.post(
            teacher,
            path(round) + "/releases",
            Map.of(
                "papers",
                List.of(
                    Map.of(
                        "studentId",
                        stranger.id().toString(),
                        "attemptId",
                        paper.path("id").asString(),
                        "gradeNumber",
                        1)))),
        200);
    val result = api.json(api.get(stranger, AttemptApi.path(paper) + "/result"), 200);
    assertEquals("RELEASED", assignment(stranger, round).path("resultStatus").asString());
    assertTrue(result.size() > 0);
  }

  @Test
  void aRoundForChosenStudentsTakesLinkSeatsToo() throws Exception {
    // Given
    val round = assign(forStudents(settings("Chosen"), student));
    val code = switched(round, true);

    // When
    val paper = api.json(start(stranger, code), 200);
    api.json(attempts.handIn(stranger, paper, null), 200);

    // Then
    assertTrue(assignment(stranger, round).path("canStart").asBoolean());
    assertEquals("LINK", rowOf(participants(round), stranger).path("entry").asString());
    assertEquals(1, gradebook("?roundId=" + id(round)).stream().filter(this::handedIn).count());
  }

  @Test
  void aClassStudentKeepsOneSeatWhicheverDoorTheyUse() throws Exception {
    // Given: a paper handed in from the assignments.
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    val first = attempts.started(student, round);
    api.json(attempts.handIn(student, first, null), 200);

    // When
    val second = api.json(start(student, code), 200);

    // Then
    assertNotEquals(first.path("id").asString(), second.path("id").asString());
    assertEquals(1, seats(round));
    assertEquals("AUDIENCE", rowOf(participants(round), student).path("entry").asString());
    assertEquals(2, assignment(student, round).path("attemptsUsed").asInt());
    api.json(attempts.handIn(student, second, null), 200);
    assertCode(409, "ATTEMPT_LIMIT_REACHED", start(student, code));

    // When & Then: the link being off never limits the audience.
    val more = assign(settings("Another", classId));
    switched(more, true);
    switched(more, false);
    api.json(attempts.start(student, more), 200);
  }

  @Test
  void aLinkSeatStartsAnewOnlyWhileTheLinkIsOn() throws Exception {
    // Given: a stranger with a running attempt, and a newcomer who has only looked.
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    val paper = api.json(start(stranger, code), 200);
    val newcomer = api.student();
    assertEquals("NEW", api.json(open(newcomer, code), 200).path("viewer").asString());

    // When
    switched(round, false);

    // Then: the newcomer is out; the seat returns, saves and hands in.
    assertCode(404, "EXAM_LINK_NOT_FOUND", start(newcomer, code));
    assertEquals(paper.path("id"), api.json(start(stranger, code), 200).path("id"));
    assertEquals(paper.path("id"), attempts.started(stranger, round).path("id"));
    api.json(attempts.save(stranger, paper, right(paper, "one")), 200);
    api.json(attempts.handIn(stranger, paper, null), 200);

    // Then: no new attempt by either door, and every read says so.
    assertCode(409, "ATTEMPT_LINK_CLOSED", start(stranger, code));
    assertCode(409, "ATTEMPT_LINK_CLOSED", attempts.start(stranger, round));
    val closed = assignment(stranger, round);
    assertTrue(!closed.path("canStart").asBoolean());
    assertEquals("HANDED_IN", closed.path("status").asString());
    assertEquals(closed, api.json(open(stranger, code), 200).path("assignment"));
    assertTrue(
        !api.json(api.get(stranger, AttemptApi.MINE + "/" + id(round)), 200)
            .path("item")
            .path("canStart")
            .asBoolean());

    // When: replaced and on, the remaining attempt may be used, also through the old code.
    api.json(replace(teacher, round, null), 200);
    switched(round, true);

    // Then
    assertTrue(assignment(stranger, round).path("canStart").asBoolean());
    assertCode(404, "EXAM_LINK_NOT_FOUND", open(newcomer, code));
    val again = api.json(start(stranger, code), 200);
    assertNotEquals(paper.path("id"), again.path("id"));
  }

  @Test
  void aStartThatWaitedForASwitchOffSeesIt() throws Exception {
    // Given
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);

    // When: the start waits for a switch that has not committed yet.
    val response = startDuringASwitchOff(round, () -> start(stranger, code));

    // Then: nothing was left behind.
    assertCode(404, "EXAM_LINK_NOT_FOUND", response);
    assertEquals(0, seats(round));
    assertEquals(0, attemptRows(round));
  }

  @Test
  void anOrdinaryStartThatWaitedForASwitchOffSeesItToo() throws Exception {
    // Given: a link seat with an attempt left.
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    api.json(attempts.handIn(stranger, api.json(start(stranger, code), 200), null), 200);

    // When
    val response = startDuringASwitchOff(round, () -> attempts.start(stranger, round));

    // Then
    assertCode(409, "ATTEMPT_LINK_CLOSED", response);
    assertEquals(1, attemptRows(round));
  }

  @Test
  void theOwnerOnlyPreviews() throws Exception {
    // Given: a teacher who could also take exams.
    val both = api.teacherWhoAlsoLearns();
    val ownClass = api.createClass(both, "Own");
    api.join(both, ownClass, student);
    val exam = api.createExam(both, "Own exam");
    val round =
        api.json(
            api.post(
                both,
                ROUNDS,
                Map.of("questionSetId", exam, "settings", settings("Mine", ownClass))),
            201);
    val code = api.json(api.put(both, link(round), 0, on(true)), 200).path("code").asString();

    // When & Then
    val preview = api.json(open(both, code), 200);
    assertEquals("OWNER", preview.path("viewer").asString());
    assertEquals(round.path("id").asString(), preview.path("roundId").asString());
    assertTrue(preview.path("assignment").isNull());
    assertCode(409, "ATTEMPT_NOT_ALLOWED", start(both, code));
    assertEquals(0, seats(round));
  }

  @Test
  void aRestrictedPersonIsRefusedByTheLinkToo() throws Exception {
    // Given: a link seat the teacher restricts, and a restricted student who then left the class.
    val round = assign(settings("Open day", classId));
    val code = switched(round, true);
    api.json(attempts.handIn(stranger, api.json(start(stranger, code), 200), null), 200);
    restrict(round, "restrict", stranger, student);
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                RoundApi.CLASSES + "/" + classId + "/members/" + student.id(),
                teacher.token(),
                null)
            .statusCode());

    // When & Then
    assertCode(409, "ATTEMPT_NOT_ALLOWED", start(stranger, code));
    assertCode(409, "ATTEMPT_NOT_ALLOWED", start(student, code));
    assertEquals(
        "AUDIENCE",
        jdbc.sql(
                "SELECT entry FROM exam_round_participant WHERE round_id = :id"
                    + " AND student_id = :student")
            .param("id", id(round))
            .param("student", student.id())
            .query(String.class)
            .single());

    // When & Then: restored, the link seat goes on.
    restrict(round, "restore", stranger);
    api.json(start(stranger, code), 200);
  }

  @Test
  void parallelCallsLeaveOneCurrentCodeAndOneAttempt() throws Exception {
    // Given
    val round = assign(settings("Race", classId));

    // When: the first turn-on many times at once.
    val codes =
        race(8, () -> api.put(teacher, link(round), 0, on(true))).stream()
            .map(response -> api.json(response, 200).path("code").asString())
            .distinct()
            .toList();

    // Then
    assertEquals(1, codes.size());
    assertEquals(1, linkRows(round, "TRUE"));

    // When & Then: replaced many times at once, one code stays current.
    race(8, () -> replace(teacher, round, null)).forEach(response -> api.json(response, 200));
    assertEquals(9, linkRows(round, "TRUE"));
    assertEquals(1, linkRows(round, "retired_at IS NULL"));

    // When & Then: one person starting many times at once gets one seat and one attempt.
    val code = api.json(api.get(teacher, link(round)), 200).path("code").asString();
    val ids =
        race(8, () -> start(stranger, code)).stream()
            .map(response -> api.json(response, 200).path("id").asString())
            .distinct()
            .toList();
    assertEquals(1, ids.size());
    assertEquals(1, seats(round));
  }

  /**
   * Sends the start while a change of the link holds the round's row, as the teacher's command
   * does, and commits the switch off only once the start waits for that row.
   */
  private HttpResponse<String> startDuringASwitchOff(
      final JsonNode round, final Callable<HttpResponse<String>> start) throws Exception {
    try (val pool = Executors.newSingleThreadExecutor()) {
      final Future<HttpResponse<String>> response =
          new TransactionTemplate(transactions)
              .execute(
                  status -> {
                    jdbc.sql("SELECT id FROM exam_round WHERE id = :id FOR UPDATE")
                        .param("id", id(round))
                        .query(Long.class)
                        .single();
                    jdbc.sql("UPDATE exam_round_link SET enabled = FALSE WHERE round_id = :id")
                        .param("id", id(round))
                        .update();
                    final Future<HttpResponse<String>> sent = pool.submit(start);
                    awaitALockWait();
                    return sent;
                  });
      return response.get();
    }
  }

  private void awaitALockWait() {
    final Instant giveUp = Instant.now().plus(Duration.ofSeconds(10));
    while (jdbc.sql("SELECT count(*) FROM pg_locks WHERE NOT granted").query(Integer.class).single()
        == 0) {
      assertTrue(Instant.now().isBefore(giveUp), "The start never waited for the round");
      Thread.onSpinWait();
    }
  }

  private int attemptRows(final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_attempt WHERE round_id = :id")
        .param("id", id(round))
        .query(Integer.class)
        .single();
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", with(settings, "maxAttempts", 2))),
        201);
  }

  private Map<String, Object> timed(final String name, final Duration until) {
    final Instant opens = clock.instant().plus(until);
    return with(
        with(settings(name, classId), "opensAt", opens.toString()),
        "closesAt",
        opens.plus(Duration.ofHours(1)).toString());
  }

  private static String link(final JsonNode round) {
    return path(round) + "/link";
  }

  private static Map<String, Object> on(final boolean enabled) {
    return Map.of("enabled", enabled);
  }

  private String switched(final JsonNode round, final boolean enabled) throws Exception {
    val answer = api.json(api.put(teacher, link(round), 0, on(enabled)), 200);
    assertEquals(enabled, answer.path("enabled").asBoolean());
    return answer.path("code").asString();
  }

  private HttpResponse<String> replace(final Person person, final JsonNode round, final String key)
      throws Exception {
    val at = link(round) + "/replacement";
    return key == null ? api.post(person, at, null) : api.postWithKey(person, at, null, key);
  }

  private HttpResponse<String> open(final Person person, final String code) throws Exception {
    return api.get(person, LINKS + code);
  }

  private HttpResponse<String> start(final Person person, final String code) throws Exception {
    return api.post(person, LINKS + code + "/attempts", null);
  }

  private HttpResponse<String> anonymous(final String method, final String at, final Object body)
      throws Exception {
    return http.request(port, method, at, null, body);
  }

  private void assertCode(
      final int status, final String code, final HttpResponse<String> response) {
    assertEquals(code, api.json(response, status).path("code").asString());
  }

  private static Long id(final JsonNode round) {
    return Long.valueOf(round.path("id").asString());
  }

  private int linkRows(final JsonNode round, final String condition) {
    return jdbc.sql("SELECT count(*) FROM exam_round_link WHERE round_id = :id AND " + condition)
        .param("id", id(round))
        .query(Integer.class)
        .single();
  }

  private int seats(final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_round_participant WHERE round_id = :id")
        .param("id", id(round))
        .query(Integer.class)
        .single();
  }

  private int classPlacesOf(final Person person) {
    return jdbc.sql("SELECT count(*) FROM teaching_class_member WHERE student_id = :id")
        .param("id", person.id())
        .query(Integer.class)
        .single();
  }

  private JsonNode assignment(final Person person, final JsonNode round) throws Exception {
    for (val item : api.json(api.get(person, AttemptApi.MINE), 200).path("items")) {
      if (item.path("id").asString().equals(round.path("id").asString())) {
        return item;
      }
    }
    throw new AssertionError("Not among the assignments");
  }

  private JsonNode participants(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants"), 200).path("items");
  }

  private static JsonNode rowOf(final JsonNode rows, final Person person) {
    for (val row : rows) {
      if (row.path("studentId").asString().equals(person.id().toString())) {
        return row;
      }
    }
    throw new AssertionError("No row of " + person.id());
  }

  private List<JsonNode> gradebook(final String filter) throws Exception {
    val rows = new ArrayList<JsonNode>();
    api.json(api.get(teacher, GRADEBOOK + filter), 200).path("items").forEach(rows::add);
    return rows;
  }

  private boolean handedIn(final JsonNode row) {
    return !row.path("handedInAt").isNull();
  }

  private HttpResponse<String> remind(final JsonNode round, final String... studentIds)
      throws Exception {
    return api.post(
        teacher,
        path(round) + "/reminders",
        Map.of("studentIds", List.of(studentIds), "text", "Please hand in"));
  }

  private void restrict(final JsonNode round, final String action, final Person... people)
      throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/" + action,
            Map.of(
                "studentIds",
                java.util.Arrays.stream(people).map(p -> p.id().toString()).toList(),
                "reason",
                "Test")),
        200);
  }

  private static Object right(final JsonNode paper, final String prompt) {
    return AttemptApi.to(paper, prompt, Map.of("optionIds", List.of("A")));
  }

  private List<HttpResponse<String>> race(
      final int times, final Callable<HttpResponse<String>> call) throws Exception {
    val ready = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(times)) {
      val futures = new ArrayList<Future<HttpResponse<String>>>();
      for (int i = 0; i < times; i++) {
        futures.add(
            pool.submit(
                () -> {
                  ready.await();
                  return call.call();
                }));
      }
      ready.countDown();
      val responses = new ArrayList<HttpResponse<String>>();
      for (val future : futures) {
        responses.add(future.get());
      }
      return responses;
    }
  }
}
