package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.CLASSES;
import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.LESSONS;
import static io.trellis.app.videolesson.LessonApi.assignmentsOf;
import static io.trellis.app.videolesson.LessonApi.terms;
import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.usecase.scheduling.OpenDueVideoAssignmentsUseCase;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Moving the due date of an assignment and cancelling it, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentChangeTest {
  private static final String ASSIGNMENTS = "/api/video-assignments";
  private static final String MINE = "/api/me/video-assignments/";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final OpenDueVideoAssignmentsUseCase openDue;
  private LessonApi api;

  @BeforeEach
  void createDriver() {
    api = new LessonApi(http, identities, port);
    clock.freeze();
  }

  @Test
  void lateAndOnTimeFollowTheCurrentDueDate() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val done = api.person(LEARNER_ROLE);
    val idle = api.person(LEARNER_ROLE);
    api.join(teacher, group, done);
    api.join(teacher, group, idle);
    val due = in(1);
    val id = give(teacher, api.savedLesson(teacher, "Moved"), now(), due, group);
    finish(id, done, due.plus(1, ChronoUnit.HOURS));
    clock.set(due.plus(2, ChronoUnit.HOURS));
    assertEquals("COMPLETED_LATE", statusOf(teacher, id, done));
    assertEquals("OVERDUE", statusOf(teacher, id, idle));

    // When
    val moved = api.json(move(teacher, id, in(2)), 200);

    // Then
    assertEquals(0, moved.path("overdue").asInt());
    assertEquals(1, moved.path("started").asInt());
    assertEquals("COMPLETED", statusOf(teacher, id, done));
    assertEquals("NOT_STARTED", statusOf(teacher, id, idle));
    val notice = noticesOf(id).getLast();
    assertEquals("DUE_DATE_CHANGED", notice.path("kind").asString());
    assertEquals(2, notice.path("recipientIds").size());
    assertEquals("Group", notice.path("context").asString());
    assertEquals(List.of("video-assignment.due-changed"), auditActions(id));
  }

  @Test
  void aNewDueDateMustFollowTheOpeningAndBeAheadAndLeaveOneLiveAssignment() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Rules");
    val opens = in(2);
    val first = give(teacher, lesson, opens, in(3), group);

    // When
    val beforeOpening = move(teacher, first, opens);
    val past = move(teacher, first, now().minusSeconds(1));
    clock.set(in(4));
    give(teacher, lesson, now(), in(2), group);
    val revived = move(teacher, first, in(1));

    // Then
    assertCode(beforeOpening, 400, "VALIDATION_FAILED");
    assertCode(past, 400, "VALIDATION_FAILED");
    assertCode(revived, 409, "VIDEO_ASSIGNMENT_ALREADY_GIVEN");
  }

  @Test
  void aCancelledAssignmentLeavesStudentsAndFiguresAndFreesTheLesson() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    val lesson = api.savedLesson(teacher, "Taken back");
    val id = give(teacher, lesson, now(), in(1), group);
    api.json(watch(student, id), 200);

    // When
    val cancelled = api.json(cancel(teacher, id), 200);

    // Then
    assertTrue(cancelled.path("cancelledAt").isString());
    assertEquals(1, cancelled.path("started").asInt());
    assertCode(api.get(student, MINE + id), 409, "VIDEO_ASSIGNMENT_CANCELLED");
    assertCode(watch(student, id), 409, "VIDEO_ASSIGNMENT_CANCELLED");
    val outsider = api.person(LEARNER_ROLE);
    assertCode(api.get(outsider, MINE + id), 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    val late = api.person(LEARNER_ROLE);
    clock.set(now().plusSeconds(1));
    api.join(teacher, group, late);
    assertCode(api.get(late, MINE + id), 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertEquals(0, read(student, "/api/me/assignments").path("items").size());
    val detail = read(teacher, ASSIGNMENTS + "/" + id);
    assertEquals(1, detail.path("rosterCounts").path("started").asInt());
    assertEquals(0, detail.path("rosterCounts").path("remindable").asInt());
    assertEquals(1, read(teacher, assignmentsOf(lesson)).path("items").size());
    assertEquals(
        "UNASSIGNED", read(teacher, LESSONS).path("items").get(0).path("status").asString());
    assertEquals(
        0, read(teacher, "/api/home/teacher").path("lessons").path("data").path("running").asInt());
    assertEquals("ASSIGNMENT_CANCELLED", noticesOf(id).getLast().path("kind").asString());
    assertEquals("Group", noticesOf(id).getLast().path("context").asString());
    assertEquals(List.of("video-assignment.cancelled"), auditActions(id));
    assertCode(move(teacher, id, in(2)), 409, "VIDEO_ASSIGNMENT_CANCELLED");
    assertCode(cancel(teacher, id), 409, "VIDEO_ASSIGNMENT_CANCELLED");
    assertCode(
        api.post(teacher, ASSIGNMENTS + "/" + id + "/reminders", Map.of("text", "Go")),
        409,
        "VIDEO_ASSIGNMENT_CANCELLED");
    val again = give(teacher, lesson, now(), in(1), group);
    assertEquals(
        0, read(teacher, ASSIGNMENTS + "/" + again).path("summary").path("started").asInt());
    api.json(cancel(teacher, again), 200);
    assertEquals(200, api.archive(teacher, group).statusCode());
  }

  @Test
  void anArchivedClassHearsNothingAndAllArchivedRefusesBothActions() throws Exception {
    // Given
    val teacher = api.teacher();
    val kept = api.createClass(teacher, "Kept");
    val archived = api.createClass(teacher, "Archived");
    val staying = api.person(LEARNER_ROLE);
    val gone = api.person(LEARNER_ROLE);
    val both = api.person(LEARNER_ROLE);
    api.join(teacher, kept, staying);
    api.join(teacher, archived, gone);
    api.join(teacher, archived, both);
    api.join(teacher, kept, both);
    val lesson = api.savedLesson(teacher, "Archive");
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(1), archived, kept)), 201)
            .path("id")
            .asString();
    // An assignment past its due date no longer blocks archiving.
    clock.set(in(2));
    assertEquals(200, api.archive(teacher, archived).statusCode());

    // When
    api.json(move(teacher, id, in(1)), 200);
    val moved = noticesOf(id).getLast();
    clock.set(in(2));
    assertEquals(200, api.archive(teacher, kept).statusCode());
    val movedAgain = move(teacher, id, in(1));
    val cancelled = cancel(teacher, id);
    val reminded = api.post(teacher, ASSIGNMENTS + "/" + id + "/reminders", Map.of("text", "Go"));

    // Then
    assertEquals(
        Set.of(String.valueOf(staying.id()), String.valueOf(both.id())),
        moved.path("recipientIds").valueStream().map(JsonNode::asString).collect(toSet()));
    assertCode(movedAgain, 409, "VIDEO_ASSIGNMENT_CLASS_ARCHIVED");
    assertCode(cancelled, 409, "VIDEO_ASSIGNMENT_CLASS_ARCHIVED");
    assertCode(reminded, 409, "VIDEO_ASSIGNMENT_CLASS_ARCHIVED");
    assertEquals("DUE_DATE_CHANGED", noticesOf(id).getLast().path("kind").asString());
    assertEquals(List.of("video-assignment.due-changed"), auditActions(id));
  }

  @Test
  void onlyTheOwnerMovesOrCancels() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val id = give(teacher, api.savedLesson(teacher, "Mine"), now(), in(1), group);
    val stranger = api.teacher();

    // When
    val moved = move(stranger, id, in(2));
    val cancelled = cancel(stranger, id);

    // Then
    assertCode(moved, 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertCode(cancelled, 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertEquals(List.of(), auditActions(id));
    assertEquals(200, api.get(teacher, CLASSES + "/" + group).statusCode());
  }

  @Test
  void cancellingBeforeTheOpeningSendsNoOpeningNotice() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val opens = in(1);
    val id = give(teacher, api.savedLesson(teacher, "Never opens"), opens, in(2), group);

    // When
    api.json(cancel(teacher, id), 200);
    clock.set(opens);
    runSchedule();

    // Then
    assertEquals(List.of("ASSIGNMENT_CANCELLED"), kindsOf(id));
  }

  @Test
  void aCancellationRacingTheScheduledOpeningEndsConsistently() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val opens = in(1);
    val id = give(teacher, api.savedLesson(teacher, "Race"), opens, in(2), group);
    clock.set(opens);

    // When
    together(
        List.of(
            () -> {
              runSchedule();
              return 0;
            },
            () -> cancel(teacher, id).statusCode()));
    runSchedule();

    // Then
    val kinds = kindsOf(id);
    assertEquals("ASSIGNMENT_CANCELLED", kinds.getLast(), kinds.toString());
    assertTrue(kinds.size() == 1 || kinds.equals(List.of("ROUND_OPENED", "ASSIGNMENT_CANCELLED")));
  }

  @Test
  void aCancellationRacingAnAnswerKeepsItOrRefusesIt() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    val id = give(teacher, api.savedLesson(teacher, "Answer race"), now(), in(1), group);

    // When
    val statuses =
        VideoAssignmentChangeTest.<Integer>together(
            List.of(() -> watch(student, id).statusCode(), () -> cancel(teacher, id).statusCode()));

    // Then
    assertEquals(200, statuses.getLast());
    val rows =
        jdbc.sql(
                "SELECT count(*) FROM video_assignment_sentence WHERE assignment_id = :id"
                    + " AND watched_at IS NOT NULL")
            .param("id", Long.valueOf(id))
            .query(Integer.class)
            .single();
    assertEquals(statuses.getFirst() == 200 ? 1 : 0, rows, statuses.toString());
    assertTrue(statuses.getFirst() == 200 || statuses.getFirst() == 409, statuses.toString());
  }

  @Test
  void twoCancellationsAtOnceCancelOnce() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val id = give(teacher, api.savedLesson(teacher, "Twice"), now(), in(1), group);

    // When
    val statuses =
        VideoAssignmentChangeTest.<Integer>together(
            List.of(
                () -> cancel(teacher, id).statusCode(), () -> cancel(teacher, id).statusCode()));

    // Then
    assertEquals(List.of(200, 409), statuses.stream().sorted().toList());
    assertEquals(List.of("video-assignment.cancelled"), auditActions(id));
    assertEquals(List.of("ROUND_OPENED", "ASSIGNMENT_CANCELLED"), kindsOf(id));
  }

  private String give(
      final LessonApi.Person teacher,
      final String lesson,
      final Instant opens,
      final Instant due,
      final String group)
      throws Exception {
    return api.json(api.assign(teacher, lesson, terms(opens, due, group)), 201)
        .path("id")
        .asString();
  }

  private HttpResponse<String> move(
      final LessonApi.Person person, final String id, final Instant due) throws Exception {
    return http.request(
        port,
        "PUT",
        ASSIGNMENTS + "/" + id + "/due-date",
        person.token(),
        Map.of("dueAt", due.toString()));
  }

  private HttpResponse<String> cancel(final LessonApi.Person person, final String id)
      throws Exception {
    return api.post(person, ASSIGNMENTS + "/" + id + "/cancel", null);
  }

  private HttpResponse<String> watch(final LessonApi.Person student, final String id)
      throws Exception {
    return http.request(port, "PUT", MINE + id + "/sentences/0/watched", student.token(), null);
  }

  private void finish(final String id, final LessonApi.Person student, final Instant completedAt) {
    jdbc.sql(
            """
            INSERT INTO video_assignment_progress
                   (assignment_id, student_id, completed_at, created_at, updated_at)
            VALUES (:assignment, :student, CAST(:completed AS timestamptz), now(), now())
            """)
        .param("assignment", Long.valueOf(id))
        .param("student", student.id())
        .param("completed", completedAt.toString())
        .update();
  }

  private String statusOf(
      final LessonApi.Person teacher, final String id, final LessonApi.Person student)
      throws Exception {
    return read(teacher, ASSIGNMENTS + "/" + id + "/students/" + student.id())
        .path("student")
        .path("status")
        .asString();
  }

  private JsonNode read(final LessonApi.Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }

  private Instant in(final int days) {
    return now().plus(Duration.ofDays(days));
  }

  private void assertCode(
      final HttpResponse<String> response, final int status, final String code) {
    assertEquals(status, response.statusCode(), response.body());
    assertEquals(code, json.readTree(response.body()).path("code").asString());
  }

  private void runSchedule() {
    try {
      openDue.execute(RequestContext.system("test", clock));
    } catch (TrellisException busy) {
      assertEquals(PlatformErrorCode.LOCK_NOT_ACQUIRED, busy.errorCode());
    }
  }

  private static <T> List<T> together(final List<Callable<T>> tasks) throws Exception {
    val barrier = new CyclicBarrier(tasks.size());
    try (val executor = Executors.newFixedThreadPool(tasks.size())) {
      val futures =
          tasks.stream()
              .map(
                  task ->
                      executor.submit(
                          () -> {
                            barrier.await(30, TimeUnit.SECONDS);
                            return task.call();
                          }))
              .toList();
      return futures.stream()
          .map(
              future -> {
                try {
                  return future.get(60, TimeUnit.SECONDS);
                } catch (Exception failed) {
                  throw new IllegalStateException(failed);
                }
              })
          .toList();
    }
  }

  private List<String> kindsOf(final String id) {
    return noticesOf(id).stream().map(notice -> notice.path("kind").asString()).toList();
  }

  private List<JsonNode> noticesOf(final String id) {
    return jdbc
        .sql(
            """
            SELECT payload::text FROM outbox_event
             WHERE event_type = :type AND aggregate_type = 'VideoAssignment' AND aggregate_id = :id
             ORDER BY id
            """)
        .param("type", InboxDeliveryRequestedV1.EVENT_TYPE)
        .param("id", id)
        .query(String.class)
        .list()
        .stream()
        .map(json::readTree)
        .toList();
  }

  private List<String> auditActions(final String id) {
    return jdbc.sql(
            "SELECT action FROM audit_event WHERE aggregate_type = 'VideoAssignment'"
                + " AND aggregate_id = :id AND action <> 'video-lesson.assigned' ORDER BY id")
        .param("id", id)
        .query(String.class)
        .list();
  }
}
