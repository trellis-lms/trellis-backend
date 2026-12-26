package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.CLASSES;
import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.LESSONS;
import static io.trellis.app.videolesson.LessonApi.assignmentsOf;
import static io.trellis.app.videolesson.LessonApi.content;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.id.UuidV7;
import io.trellis.common.time.MutableClock;
import io.trellis.learningcontent.application.videolesson.usecase.scheduling.OpenDueVideoAssignmentsUseCase;
import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.api.event.InboxDeliveryRequestedV1;
import io.trellis.platform.events.envelope.EventEnvelope;
import io.trellis.platform.events.transport.EventTransport;
import io.trellis.platform.events.transport.OutboundEvent;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Giving video lessons to classes against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentApiTest {
  private static final String ASSIGNMENTS = "/api/video-assignments";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final EventTransport transport;
  private final OpenDueVideoAssignmentsUseCase openDue;
  private LessonApi api;

  @BeforeEach
  void createDriver() {
    api = new LessonApi(http, identities, port);
    clock.freeze();
  }

  @Test
  void anAssignmentKeepsItsRevisionAndCountsAStudentInTwoClassesOnce() throws Exception {
    // Given
    val teacher = api.teacher();
    val morning = api.createClass(teacher, "Morning");
    val evening = api.createClass(teacher, "Evening");
    val both = api.person(LEARNER_ROLE);
    val one = api.person(LEARNER_ROLE);
    api.join(teacher, morning, both);
    api.join(teacher, evening, both);
    api.join(teacher, evening, one);
    val lesson = api.savedLesson(teacher, "Old title");

    // When
    val assigned =
        api.json(api.assign(teacher, lesson, terms(now(), in(2), morning, evening)), 201);
    api.json(api.save(teacher, lesson, 2, content("New title")), 201);

    // Then
    val id = assigned.path("id").asString();
    assertEquals(2, assigned.path("students").asInt());
    assertEquals(0, assigned.path("completed").asInt());
    assertEquals(0, assigned.path("completionRate").asInt());
    assertEquals("WATCH", assigned.path("steps").get(0).asString());
    val detail = read(teacher, ASSIGNMENTS + "/" + id);
    assertEquals("Old title", detail.path("content").path("title").asString());
    assertEquals("Old title", detail.path("summary").path("title").asString());
    assertEquals(2, detail.path("rosterCounts").path("total").asInt());
    val students = read(teacher, ASSIGNMENTS + "/" + id + "/students").path("items");
    assertEquals(2, students.size());
    assertEquals("NOT_STARTED", students.get(0).path("status").asString());
    assertEquals("External user", students.get(0).path("name").asString());
    assertEquals(
        id, read(teacher, assignmentsOf(lesson)).path("items").get(0).path("id").asString());
    assertEquals(
        id,
        read(teacher, ASSIGNMENTS + "?classId=" + evening)
            .path("items")
            .get(0)
            .path("id")
            .asString());
    val card = read(teacher, LESSONS).path("items").get(0);
    assertEquals("ACTIVE", card.path("status").asString());
    assertEquals("New title", card.path("title").asString());
    assertEquals(id, card.path("current").path("id").asString());
    assertEquals(2, card.path("current").path("classes").size());
    assertEquals(1, card.path("figures").path("assignments").asInt());
    assertEquals(2, card.path("figures").path("students").asInt());
    val totals = read(teacher, LESSONS + "/totals");
    assertEquals(1, totals.path("active").asInt());
    assertEquals(0, totals.path("overdue").asInt());
  }

  @Test
  void theRosterTellsWhereEachStudentStandsAndLeavesFormerMembersOutOfTheCounts() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val done = student(teacher, group, "Done");
    val late = student(teacher, group, "Late");
    val started = student(teacher, group, "Started");
    val idle = student(teacher, group, "Idle");
    val gone = student(teacher, group, "Gone");
    val lesson = api.savedLesson(teacher, "Roster");
    val due = in(2);
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), due, group)), 201).path("id").asString();
    progress(id, done, due);
    progress(id, late, due.plus(1, ChronoUnit.MICROS));
    progress(id, started, null);
    progress(id, gone, null);
    api.remove(teacher, group, gone);
    clock.set(due.plus(Duration.ofHours(1)));
    val joinedAfterDue = student(teacher, group, "Afterwards");

    // When
    val detail = read(teacher, ASSIGNMENTS + "/" + id);

    // Then: by name; the former member is listed and left out of the summary
    val rows = list(read(teacher, ASSIGNMENTS + "/" + id + "/students").path("items"));
    assertEquals(
        List.of("Done", "Gone", "Idle", "Late", "Started"),
        rows.stream().map(row -> row.path("name").asString()).toList());
    assertEquals(
        List.of("COMPLETED", "OVERDUE", "OVERDUE", "COMPLETED_LATE", "OVERDUE"),
        rows.stream().map(row -> row.path("status").asString()).toList());
    assertTrue(rows.get(1).path("formerMember").asBoolean());
    assertTrue(rows.get(1).path("className").isNull());
    assertEquals("Group", rows.getFirst().path("className").asString());
    assertEquals(4, detail.path("summary").path("students").asInt());
    assertEquals(2, detail.path("summary").path("completed").asInt());
    assertEquals(2, detail.path("summary").path("overdue").asInt());
    assertEquals(50, detail.path("summary").path("completionRate").asInt());
    assertFalse(
        rows.stream()
            .anyMatch(
                row ->
                    row.path("studentId").asString().equals(String.valueOf(joinedAfterDue.id()))));
    assertEquals(List.of(), titles(teacher, "?status=ACTIVE"), "no due date is ahead any more");
    assertEquals(List.of("Roster"), titles(teacher, "?status=ENDED"));
    assertEquals(List.of("Roster"), titles(teacher, "?status=OVERDUE"));
    assertEquals(2, read(teacher, LESSONS + "/totals").path("overdue").asInt());
    assertEquals(idle.id(), Long.valueOf(rows.get(2).path("studentId").asString()));
  }

  @Test
  void theListFiltersByStateFindsClassNamesAndPagesByDueDate() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Lớp Sáng");
    val other = api.createClass(teacher, "Evening");
    val later = api.savedLesson(teacher, "Later");
    val sooner = api.savedLesson(teacher, "Sooner");
    api.savedLesson(teacher, "Idle");
    api.created(teacher, content("Draft"));
    api.json(api.assign(teacher, later, terms(now(), in(5), other)), 201);
    api.json(api.assign(teacher, sooner, terms(now(), in(1), group)), 201);

    // When
    val first = read(teacher, LESSONS + "?sort=DUE&first=1");
    val second =
        read(teacher, LESSONS + "?sort=DUE&first=5&after=" + first.path("nextCursor").asString());

    // Then
    assertEquals("Sooner", first.path("items").get(0).path("title").asString());
    assertEquals(
        List.of("Later", "Draft", "Idle"),
        list(second.path("items")).stream().map(row -> row.path("title").asString()).toList());
    assertFalse(second.path("hasNext").asBoolean());
    assertEquals(List.of("Sooner"), titles(teacher, "?q=lop%20sang"));
    assertEquals(List.of("Idle"), titles(teacher, "?status=UNASSIGNED"));
    assertEquals(List.of("Draft"), titles(teacher, "?status=DRAFT"));
    assertEquals(List.of("Draft", "Idle", "Later", "Sooner"), titles(teacher, "?sort=TITLE"));
    val byTitle = read(teacher, LESSONS + "?sort=TITLE&first=2");
    assertEquals(
        List.of("Later", "Sooner"),
        titles(teacher, "?sort=TITLE&after=" + byTitle.path("nextCursor").asString()));
  }

  @Test
  void assigningIsRefusedWithoutASavedPlayableLessonOwnClassesAndWholeTerms() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val archived = api.createClass(teacher, "Archived");
    api.json(api.archive(teacher, archived), 200);
    val stranger = api.teacher();
    val foreign = api.createClass(stranger, "Foreign");
    val draft = api.created(teacher, content("Draft")).path("id").asString();
    val lesson = api.savedLesson(teacher, "Saved");
    val refused = api.savedLesson(teacher, "Refused");
    api.embedding(teacher, refused, true);
    val window = terms(now(), in(1), group);
    val noSteps = terms(now(), in(1), group);
    noSteps.put("steps", List.of());

    // When
    val notSaved = api.assign(teacher, draft, window);
    val embed = api.assign(teacher, refused, window);
    val noClass = api.assign(teacher, lesson, terms(now(), in(1)));
    val noStep = api.assign(teacher, lesson, noSteps);
    val backwards = api.assign(teacher, lesson, terms(in(1), in(1), group));
    val foreignClass = api.assign(teacher, lesson, terms(now(), in(1), foreign));
    val malformedClass = api.assign(teacher, lesson, terms(now(), in(1), "x"));
    val archivedClass = api.assign(teacher, lesson, terms(now(), in(1), archived));
    val foreignLesson = api.assign(stranger, lesson, terms(now(), in(1), foreign));
    val asStudent = api.assign(api.person(LEARNER_ROLE), lesson, window);

    // Then
    assertCode(notSaved, 409, "VIDEO_ASSIGNMENT_NOT_SAVED");
    assertCode(embed, 409, "VIDEO_ASSIGNMENT_EMBED_REFUSED");
    assertEquals(400, noClass.statusCode(), noClass.body());
    assertEquals(400, noStep.statusCode(), noStep.body());
    assertEquals(400, backwards.statusCode(), backwards.body());
    assertCode(foreignClass, 404, "VIDEO_ASSIGNMENT_CLASS_NOT_FOUND");
    assertCode(malformedClass, 404, "VIDEO_ASSIGNMENT_CLASS_NOT_FOUND");
    assertCode(archivedClass, 409, "VIDEO_ASSIGNMENT_CLASS_ARCHIVED");
    assertCode(foreignLesson, 404, "VIDEO_LESSON_NOT_FOUND");
    assertEquals(403, asStudent.statusCode(), asStudent.body());
    assertEquals(0, read(teacher, assignmentsOf(lesson)).path("items").size());
    api.embedding(teacher, refused, false);
    api.json(api.assign(teacher, refused, window), 201);
  }

  @Test
  void aDueDateThatHasPassedIsRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Too late");

    // When
    val passed = api.assign(teacher, lesson, terms(in(-2), in(-1), group));
    val thisInstant = api.assign(teacher, lesson, terms(in(-1), now(), group));

    // Then
    assertEquals(400, passed.statusCode(), passed.body());
    assertEquals(400, thisInstant.statusCode(), thisInstant.body());
    assertTrue(passed.body().contains("WINDOW"), passed.body());
    assertEquals(0, read(teacher, assignmentsOf(lesson)).path("items").size());
  }

  @Test
  void aTranscriptThatRefusesEmbeddingStopsTheAssignment() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val video = UUID.randomUUID().toString().replace("-", "").substring(0, 11);
    val transcript =
        api.post(teacher, "/api/video-transcripts", Map.of("videoId", video, "language", "en"));
    assertTrue(transcript.statusCode() < 300, transcript.body());
    val transcriptId = api.json(transcript, transcript.statusCode()).path("id").asString();
    val content = content("From captions");
    content.put("videoId", video);
    content.put("transcriptId", transcriptId);
    val lesson = api.created(teacher, content).path("id").asString();
    api.json(api.save(teacher, lesson, 1, content), 201);
    jdbc.sql(
            "UPDATE video_transcript SET status = 'FAILED', failure_code = 'EMBED_DISABLED',"
                + " completed_at = now()"
                + " WHERE id = :id")
        .param("id", Long.valueOf(transcriptId))
        .update();

    // When
    val refused = api.assign(teacher, lesson, terms(now(), in(1), group));

    // Then
    assertCode(refused, 409, "VIDEO_ASSIGNMENT_EMBED_REFUSED");
  }

  @Test
  void theSameLessonIsRefusedToAClassUntilItsDueDate() throws Exception {
    // Given
    val teacher = api.teacher();
    val first = api.createClass(teacher, "First");
    val second = api.createClass(teacher, "Second");
    val lesson = api.savedLesson(teacher, "Twice");
    val due = in(1);
    api.json(api.assign(teacher, lesson, terms(now(), due, first)), 201);

    // When
    val again = api.assign(teacher, lesson, terms(now(), in(3), second, first));
    val otherClass = api.assign(teacher, lesson, terms(now(), in(3), second));
    clock.set(due);
    val atDue = api.assign(teacher, lesson, terms(now(), in(1), first));

    // Then
    assertCode(again, 409, "VIDEO_ASSIGNMENT_ALREADY_GIVEN");
    val problem = json.readTree(again.body());
    assertEquals("First", problem.path("classNames").get(0).asString());
    assertEquals(1, problem.path("classNames").size());
    assertEquals(due.toString(), problem.path("dueAt").asString());
    assertEquals(201, otherClass.statusCode(), otherClass.body());
    assertEquals(201, atDue.statusCode(), atDue.body());
  }

  @Test
  void assignsAtOnceToOneClassGiveOneAssignmentAndOneNotice() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val lesson = api.savedLesson(teacher, "Race");
    val window = terms(now(), in(1), group);

    // When
    val statuses =
        together(
            IntStream.range(0, 4)
                .<Callable<Integer>>mapToObj(
                    index -> () -> api.assign(teacher, lesson, window).statusCode())
                .toList());

    // Then
    assertEquals(List.of(201, 409, 409, 409), statuses.stream().sorted().toList());
    val assignments = read(teacher, assignmentsOf(lesson)).path("items");
    assertEquals(1, assignments.size());
    assertEquals(1, noticesOf(assignments.get(0).path("id").asString()).size());
  }

  @Test
  void theSameIdempotencyKeyGivesTheFirstAnswerAgain() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Once");
    val window = terms(now(), in(1), group);
    val key = UUID.randomUUID().toString();

    // When
    val first = keyed(teacher, lesson, window, key);
    val second = keyed(teacher, lesson, window, key);

    // Then
    assertEquals(201, second.statusCode(), second.body());
    assertEquals(
        api.json(first, 201).path("id").asString(), api.json(second, 201).path("id").asString());
    assertEquals(1, read(teacher, assignmentsOf(lesson)).path("items").size());
  }

  @Test
  void eachStudentsNoticeNamesTheClassTheyGotTheLessonThrough() throws Exception {
    // Given: one student in both classes and one only in the second.
    val teacher = api.teacher();
    val morning = api.createClass(teacher, "Morning");
    val evening = api.createClass(teacher, "Evening");
    val both = api.person(LEARNER_ROLE);
    val late = api.person(LEARNER_ROLE);
    api.join(teacher, morning, both);
    api.join(teacher, evening, both);
    api.join(teacher, evening, late);
    val lesson = api.savedLesson(teacher, "Shared");

    // When: the evening class is named first.
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(2), evening, morning)), 201)
            .path("id")
            .asString();

    // Then: the order of the assignment decides for the student in both.
    val told = new HashMap<String, String>();
    for (val notice : noticesOf(id)) {
      notice
          .path("recipientIds")
          .forEach(recipient -> told.put(recipient.asString(), notice.path("context").asString()));
    }
    assertEquals(
        Map.of(String.valueOf(both.id()), "Evening", String.valueOf(late.id()), "Evening"), told);

    // When: the morning class is named first, so the two students are told apart.
    val next =
        api.json(
                api.assign(
                    teacher,
                    api.savedLesson(teacher, "Shared again"),
                    terms(now(), in(2), morning, evening)),
                201)
            .path("id")
            .asString();

    // Then
    assertEquals(
        Set.of("Morning " + both.id(), "Evening " + late.id()),
        noticesOf(next).stream()
            .map(
                notice ->
                    notice.path("context").asString()
                        + " "
                        + notice.path("recipientIds").get(0).asString())
            .collect(Collectors.toSet()));
  }

  @Test
  void aScheduledOpeningIsAnnouncedOnceEvenWhileRunsAndAnAssignmentRace() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    val scheduled = api.savedLesson(teacher, "Scheduled");
    val atOnce = api.savedLesson(teacher, "At once");
    val opens = in(1);
    val id =
        api.json(api.assign(teacher, scheduled, terms(opens, in(3), group)), 201)
            .path("id")
            .asString();
    runSchedule();
    assertEquals(0, noticesOf(id).size());
    clock.set(opens);
    val window = terms(now(), in(3), group);

    // When
    val work = new ArrayList<Callable<String>>();
    IntStream.range(0, 3)
        .forEach(
            index ->
                work.add(
                    () -> {
                      runSchedule();
                      return "";
                    }));
    work.add(() -> api.json(api.assign(teacher, atOnce, window), 201).path("id").asString());
    val results = together(work);
    runSchedule();

    // Then
    val notices = noticesOf(id);
    assertEquals(1, notices.size());
    assertEquals(1, noticesOf(results.getLast()).size());
    val notice = notices.getFirst();
    assertEquals("ROUND_OPENED", notice.path("kind").asString());
    assertEquals("VIDEO_ASSIGNMENT", notice.path("targetType").asString());
    assertEquals("Scheduled", notice.path("subject").asString());
    assertEquals("Group", notice.path("context").asString());
    assertEquals("video-assignment-" + id, notice.path("dedupeKey").asString());
    assertEquals(1, notice.path("recipientIds").size());
    assertEquals(String.valueOf(student.id()), notice.path("recipientIds").get(0).asString());
  }

  @Test
  void anExamRoundWithTheSameNumberStillNotifies() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    val lesson = api.savedLesson(teacher, "Numbers");
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(1), group)), 201)
            .path("id")
            .asString();
    val assignmentNotice =
        json.treeToValue(noticesOf(id).getFirst(), InboxDeliveryRequestedV1.class);
    val roundNotice =
        new InboxDeliveryRequestedV1(
            InboxItemKind.ROUND_OPENED,
            assignmentNotice.recipientIds(),
            "An exam round",
            null,
            null,
            InboxTargetType.EXAM_ROUND,
            id,
            id,
            assignmentNotice.occurredAt());

    // When
    send(roundNotice);
    send(assignmentNotice);

    // Then
    Awaitility.await()
        .atMost(Duration.ofSeconds(15))
        .until(
            () ->
                jdbc.sql(
                            "SELECT count(*) FROM inbox_item WHERE recipient_id = :recipient"
                                + " AND kind = 'ROUND_OPENED'")
                        .param("recipient", student.id())
                        .query(Long.class)
                        .single()
                    == 2);
  }

  @Test
  void aClassWithAnUnfinishedStudentCannotBeArchivedBeforeTheDueDate() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, group, student);
    val lesson = api.savedLesson(teacher, "Blocking");
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(1), group)), 201)
            .path("id")
            .asString();

    // When
    val refused = api.archive(teacher, group);
    progress(id, student, now());
    val allowed = api.archive(teacher, group);

    // Then
    val blocker = api.json(refused, 409).path("blockers").get(0);
    assertEquals("VIDEO_ASSIGNMENT", blocker.path("kind").asString());
    assertEquals("Blocking", blocker.path("name").asString());
    assertEquals(id, blocker.path("targetId").asString());
    assertEquals(200, allowed.statusCode(), allowed.body());
    assertTrue(
        read(teacher, ASSIGNMENTS + "/" + id)
            .path("summary")
            .path("classes")
            .get(0)
            .path("archived")
            .asBoolean());
  }

  @Test
  void aPassedDueDateDoesNotBlockArchiving() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val lesson = api.savedLesson(teacher, "Past");
    val due = in(1);
    api.json(api.assign(teacher, lesson, terms(now(), due, group)), 201);

    // When
    clock.set(due);
    val archived = api.archive(teacher, group);

    // Then
    assertEquals(200, archived.statusCode(), archived.body());
  }

  @Test
  void onlyTheOwnerReadsAssignments() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Mine");
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(1), group)), 201)
            .path("id")
            .asString();
    val stranger = api.teacher();
    val student = api.person(LEARNER_ROLE);

    // When
    val detail = api.get(stranger, ASSIGNMENTS + "/" + id);
    val ofLesson = api.get(stranger, assignmentsOf(lesson));
    val ofClass = api.get(stranger, ASSIGNMENTS + "?classId=" + group);
    val asStudent = api.get(student, ASSIGNMENTS + "/" + id);
    val malformed = api.get(teacher, ASSIGNMENTS + "/abc");

    // Then
    assertCode(detail, 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertCode(ofLesson, 404, "VIDEO_LESSON_NOT_FOUND");
    assertCode(ofClass, 404, "VIDEO_ASSIGNMENT_CLASS_NOT_FOUND");
    assertEquals(403, asStudent.statusCode(), asStudent.body());
    assertCode(malformed, 404, "VIDEO_ASSIGNMENT_NOT_FOUND");
    assertEquals(0, read(stranger, LESSONS).path("items").size());
    assertEquals(200, api.get(teacher, CLASSES + "/" + group).statusCode());
  }

  @Test
  void savingAndAssigningLeaveAnAuditRow() throws Exception {
    // Given
    val teacher = api.teacher();
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Audited");

    // When
    val id =
        api.json(api.assign(teacher, lesson, terms(now(), in(1), group)), 201)
            .path("id")
            .asString();

    // Then
    assertEquals(List.of("video-lesson.saved"), auditActions("VideoLesson", lesson));
    assertEquals(List.of("video-lesson.assigned"), auditActions("VideoAssignment", id));
  }

  @Test
  void writesPastTheLimitAreRefused() throws Exception {
    // Given
    val teacher = api.teacher();
    val lesson = api.savedLesson(teacher, "Limited");

    // When: two writes are used up already
    var accepted = 2;
    HttpResponse<String> response = api.embedding(teacher, lesson, false);
    while (response.statusCode() == 204 && accepted < 200) {
      accepted++;
      response = api.embedding(teacher, lesson, false);
    }

    // Then
    assertEquals(429, response.statusCode(), response.body());
    // The bucket refills by the wall clock while the requests run.
    assertTrue(accepted >= 120, "accepted " + accepted);
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }

  private Instant in(final int days) {
    return now().plus(Duration.ofDays(days));
  }

  private LessonApi.Person student(
      final LessonApi.Person teacher, final String classId, final String name) throws Exception {
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, classId, student);
    jdbc.sql("UPDATE users SET display_name = :name WHERE id = :id")
        .param("name", name)
        .param("id", student.id())
        .update();
    return student;
  }

  /** Stands in for the student endpoints of the next step. */
  private void progress(
      final String assignmentId, final LessonApi.Person student, final Instant completedAt) {
    jdbc.sql(
            """
            INSERT INTO video_assignment_progress
                   (assignment_id, student_id, completed_at, created_at, updated_at)
            VALUES (:assignment, :student, CAST(:completed AS timestamptz), now(), now())
            """)
        .param("assignment", Long.valueOf(assignmentId))
        .param("student", student.id())
        .param("completed", completedAt == null ? null : completedAt.toString())
        .update();
  }

  private JsonNode read(final LessonApi.Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private List<String> titles(final LessonApi.Person teacher, final String query) throws Exception {
    return list(read(teacher, LESSONS + query).path("items")).stream()
        .map(row -> row.path("title").asString())
        .toList();
  }

  private static List<JsonNode> list(final JsonNode array) {
    return StreamSupport.stream(array.spliterator(), false).toList();
  }

  private void assertCode(
      final HttpResponse<String> response, final int status, final String code) {
    assertEquals(status, response.statusCode(), response.body());
    assertEquals(code, json.readTree(response.body()).path("code").asString());
  }

  private HttpResponse<String> keyed(
      final LessonApi.Person teacher,
      final String lessonId,
      final Map<String, Object> window,
      final String key)
      throws Exception {
    return http.request(
        port,
        "POST",
        assignmentsOf(lessonId),
        teacher.token(),
        window,
        Map.of("Idempotency-Key", key));
  }

  private void runSchedule() {
    try {
      openDue.execute(RequestContext.system("test", clock));
    } catch (TrellisException busy) {
      assertEquals(PlatformErrorCode.LOCK_NOT_ACQUIRED, busy.errorCode());
    }
  }

  /** Starts every task at the same moment and returns the results in the given order. */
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
      val results = new ArrayList<T>();
      for (val future : futures) {
        results.add(future.get(60, TimeUnit.SECONDS));
      }
      return results;
    }
  }

  private List<JsonNode> noticesOf(final String assignmentId) {
    return jdbc
        .sql(
            """
            SELECT payload::text FROM outbox_event
             WHERE event_type = :type AND aggregate_type = 'VideoAssignment' AND aggregate_id = :id
            """)
        .param("type", InboxDeliveryRequestedV1.EVENT_TYPE)
        .param("id", assignmentId)
        .query(String.class)
        .list()
        .stream()
        .map(json::readTree)
        .toList();
  }

  private List<String> auditActions(final String aggregateType, final String aggregateId) {
    return jdbc.sql(
            "SELECT action FROM audit_event WHERE aggregate_type = :type AND aggregate_id = :id"
                + " ORDER BY id")
        .param("type", aggregateType)
        .param("id", aggregateId)
        .query(String.class)
        .list();
  }

  private void send(final InboxDeliveryRequestedV1 notice) {
    val eventId = UuidV7.next();
    val envelope =
        new EventEnvelope(
            eventId,
            InboxDeliveryRequestedV1.EVENT_TYPE,
            InboxDeliveryRequestedV1.EVENT_VERSION,
            "Test",
            notice.targetId(),
            null,
            notice.occurredAt(),
            "test",
            "test-" + eventId,
            null,
            null,
            json.valueToTree(notice));
    val event =
        new OutboundEvent(
            eventId,
            InboxDeliveryRequestedV1.EVENT_TYPE,
            notice.targetId(),
            json.writeValueAsBytes(envelope),
            Map.of());
    transport.send(List.of(event), Duration.ofSeconds(15));
  }
}
