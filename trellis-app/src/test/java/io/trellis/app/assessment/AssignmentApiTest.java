package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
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
import io.trellis.app.videolesson.LessonApi;
import io.trellis.common.time.MutableClock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** A student's to-do list, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class AssignmentApiTest {
  private static final String MINE = "/api/me/assignments";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private RoundApi api;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAStudentAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void theStatusesFollowTheRoundAndDraftsAndCancelledOnesAreNotShown() throws Exception {
    // Given
    assign(window("Upcoming", 10, 100));
    assign(settings("To do", classId));
    assign(window("Missed", 0, 5));
    api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", settings("Draft", classId), "draft", true)),
        201);
    val cancelled = assign(settings("Cancelled", classId));
    api.json(api.command(teacher, path(cancelled) + "/cancel", 2, Map.of("reason", "Off")), 200);

    // When
    clock.advance(Duration.ofMinutes(6));
    val mine = list(student);

    // Then
    assertEquals(List.of("Missed:MISSED", "Upcoming:UPCOMING", "To do:TO_DO"), lines(mine));
    assertEquals("Midterm", mine.path(0).path("title").asString());
    assertEquals("Class A", mine.path(0).path("className").asString());
  }

  @Test
  void aStudentWhoJoinedLateSeesOpenRoundsAndNoMissedOnes() throws Exception {
    // Given
    val open = assign(settings("Open", classId));
    val over = assign(window("Over", 0, 5));
    val chosen = assign(forStudents(settings("Chosen", classId), student));
    clock.advance(Duration.ofMinutes(10));
    val late = api.student();

    // When
    api.join(teacher, classId, late);

    // Then
    assertEquals(List.of("Open:TO_DO"), lines(list(late)));
    api.json(api.get(late, MINE + "/" + over.path("id").asString()), 404);
    api.json(api.get(late, MINE + "/" + chosen.path("id").asString()), 404);
    api.json(api.get(late, MINE + "/" + open.path("id").asString()), 200);
  }

  @Test
  void anEarlyCloseTellsTheStudentWhenItStopped() throws Exception {
    // Given
    val round = assign(window("Early", 0, 60));
    val detail = MINE + "/" + round.path("id").asString();
    val planned = list(student).path(0).path("closesAt").asString();
    assertTrue(list(student).path(0).path("closedAt").isNull());

    // When
    clock.advance(Duration.ofMinutes(5));
    api.json(api.command(teacher, path(round) + "/close", 2, Map.of("reason", "Bell")), 200);
    val item = list(student).path(0);
    val read = api.json(api.get(student, detail), 200).path("item");

    // Then
    assertEquals(at(0), item.path("closedAt").asString());
    assertEquals(at(0), read.path("closedAt").asString());
    assertEquals(planned, item.path("closesAt").asString());
  }

  @Test
  void theDetailShowsNoQuestionAndIsNotFoundOutsideTheRound() throws Exception {
    // Given
    val round = assign(settings("R", classId));
    val detail = MINE + "/" + round.path("id").asString();

    // When
    val read = api.json(api.get(student, detail), 200);

    // Then
    assertEquals(2, read.path("questionCount").asInt());
    assertFalse(read.toString().contains("answerKey"));
    assertFalse(read.toString().contains("prompt"));
    api.json(api.get(api.student(), detail), 404);
    api.json(api.get(student, MINE + "/not-an-id"), 404);
    api.json(api.get(teacher, MINE), 403);
  }

  @Test
  void aRemovedStudentNoLongerSeesTheRoundAndARestrictedOneIsMarked() throws Exception {
    // Given
    val round = assign(settings("R", classId));
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/restrict",
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Absent")),
        200);
    assertTrue(list(student).path(0).path("restricted").asBoolean());

    // When
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                RoundApi.CLASSES + "/" + classId + "/members/" + student.id(),
                teacher.token(),
                null)
            .statusCode());

    // Then
    assertEquals(0, list(student).size());
  }

  @Test
  void videoLessonsStandInTheSameListSortedByDueDate() throws Exception {
    // Given: an exam due between two lessons.
    assign(with(window("Exam", 0, 200), "dueAt", at(120)));
    val soon = video("Soon", 0, 60);
    video("Later", 30, 180);
    val done = video("Done", 0, 90);
    val lessonsBefore = lines(list(student));

    // When
    watch(soon);
    clock.advance(Duration.ofMinutes(91));
    watch(done);
    watch(done, 1);
    val mine = list(student);

    // Then
    assertEquals(
        List.of("Soon:TO_DO", "Done:TO_DO", "Exam:TO_DO", "Later:UPCOMING"), lessonsBefore);
    assertEquals(
        List.of("Soon:IN_PROGRESS", "Done:HANDED_IN", "Exam:TO_DO", "Later:TO_DO"), lines(mine));
    val item = mine.path(1);
    assertEquals("VIDEO", item.path("kind").asString());
    assertEquals("Sample channel", item.path("title").asString());
    assertEquals("Class A", item.path("className").asString());
    assertEquals(done, item.path("id").asString());
    assertTrue(item.path("late").asBoolean());
    assertEquals(at(0), item.path("lastHandedInAt").asString());
    assertTrue(item.path("closesAt").isNull());
    assertFalse(item.path("canStart").asBoolean());
    assertTrue(mine.path(0).path("canStart").asBoolean(), "late work is still taken");
    assertEquals(0, item.path("attemptsUsed").asInt());
  }

  @Test
  void aLessonLeavesTheListWithItsStudentAndIsMissedWhenTheClassIsArchived() throws Exception {
    // Given
    video("Lesson", 0, 30);
    clock.advance(Duration.ofMinutes(31));
    val late = api.student();
    api.join(teacher, classId, late);
    assertEquals(List.of(), lines(list(late)), "joined after the due date");

    // When
    val detail = api.json(api.get(teacher, RoundApi.CLASSES + "/" + classId), 200);
    assertEquals(
        200,
        http.request(
                port,
                "POST",
                RoundApi.CLASSES + "/" + classId + "/archive",
                teacher.token(),
                null,
                Map.of("If-Match", "\"" + detail.path("version").asLong() + "\""))
            .statusCode());

    // Then
    assertEquals(List.of("Lesson:MISSED"), lines(list(student)));
    assertFalse(list(student).path(0).path("canStart").asBoolean());
  }

  /** A lesson of two captions that is finished by watching both. */
  private String video(final String title, final int opens, final int due) throws Exception {
    val content = LessonApi.content(title);
    content.put("keyCueIndexes", List.of(0, 1));
    val lesson = api.json(api.post(teacher, "/api/video-lessons", content), 201);
    val id = lesson.path("id").asString();
    assertEquals(
        201,
        http.request(
                port,
                "POST",
                "/api/video-lessons/" + id + "/revisions",
                teacher.token(),
                content,
                Map.of("If-Match", "\"1\""))
            .statusCode());
    return api.json(
            api.post(
                teacher,
                "/api/video-lessons/" + id + "/assignments",
                Map.of(
                    "classIds",
                    List.of(classId),
                    "opensAt",
                    at(opens),
                    "dueAt",
                    at(due),
                    "steps",
                    List.of("WATCH"))),
            201)
        .path("id")
        .asString();
  }

  private void watch(final String assignmentId) throws Exception {
    watch(assignmentId, 0);
  }

  private void watch(final String assignmentId, final int cue) throws Exception {
    val path = "/api/me/video-assignments/" + assignmentId + "/sentences/" + cue + "/watched";
    assertEquals(200, http.request(port, "PUT", path, student.token(), null).statusCode());
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private Map<String, Object> window(final String name, final int opens, final int closes) {
    return with(with(settings(name, classId), "opensAt", at(opens)), "closesAt", at(closes));
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private JsonNode list(final Person who) throws Exception {
    return api.json(api.get(who, MINE), 200).path("items");
  }

  private static List<String> lines(final JsonNode items) {
    val lines = new ArrayList<String>();
    for (val item : items) {
      lines.add(item.path("name").asString() + ":" + item.path("status").asString());
    }
    return lines;
  }
}
