package io.trellis.app.videolesson;

import static io.trellis.app.videolesson.LessonApi.LEARNER_ROLE;
import static io.trellis.app.videolesson.LessonApi.assignmentsOf;
import static io.trellis.app.videolesson.LessonApi.terms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** The pages of video assignments and of the students of one. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentListTest {
  private static final String ASSIGNMENTS = "/api/video-assignments?classId=";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private LessonApi api;
  private LessonApi.Person teacher;

  @BeforeEach
  void createDriver() {
    api = new LessonApi(http, identities, port);
    clock.freeze();
    teacher = api.teacher();
  }

  @Test
  void bothListsComeNewestFirstAPageAtATimeWithoutGapsOrRepeats() throws Exception {
    // Given: five lessons for one class, and one lesson for five classes.
    val group = api.createClass(teacher, "Group");
    final List<String> ofClass = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      ofClass.addFirst(assign(api.savedLesson(teacher, "Lesson " + i), group));
    }
    val shared = api.savedLesson(teacher, "Shared");
    final List<String> ofLesson = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      ofLesson.addFirst(assign(shared, api.createClass(teacher, "Class " + i)));
    }

    // When & Then
    assertEquals(ofClass, walk(ASSIGNMENTS + group + "&first=2", "id"));
    assertEquals(ofLesson, walk(assignmentsOf(shared) + "?first=2", "id"));
    val whole = read(ASSIGNMENTS + group);
    assertEquals(5, whole.path("items").size());
    assertFalse(whole.path("hasNext").asBoolean());
    assertEquals(1, read(ASSIGNMENTS + group + "&first=0").path("items").size());
    assertEquals(5, read(ASSIGNMENTS + group + "&first=500").path("items").size());
  }

  @Test
  void anotherTeacherAStudentNobodyAndABadCursorAreRefused() throws Exception {
    // Given
    val group = api.createClass(teacher, "Group");
    val lesson = api.savedLesson(teacher, "Mine");
    assign(lesson, group);
    val stranger = api.teacher();
    val student = api.person(LEARNER_ROLE);

    // When & Then
    for (val path : List.of(ASSIGNMENTS + group, assignmentsOf(lesson))) {
      assertEquals(404, api.get(stranger, path).statusCode());
      assertEquals(403, api.get(student, path).statusCode());
      assertEquals(401, http.request(port, "GET", path, null, null).statusCode());
      val bad = path + (path.contains("?") ? "&" : "?") + "after=nonsense";
      assertEquals("INVALID_CURSOR", api.json(api.get(teacher, bad), 400).path("code").asString());
    }
  }

  @Test
  void aPageTakesAsManyStatementsForOneAssignmentAsForMany() throws Exception {
    // Given
    val group = api.createClass(teacher, "Group");
    api.join(teacher, group, api.person(LEARNER_ROLE));
    val lesson = api.savedLesson(teacher, "First");
    assign(lesson, group);
    val ofClass = ASSIGNMENTS + group;
    val few = statementsFor(ofClass);
    val fewOfLesson = statementsFor(assignmentsOf(lesson));

    // When
    for (int i = 0; i < 4; i++) {
      assign(api.savedLesson(teacher, "More " + i), group);
      assign(lesson, api.createClass(teacher, "Class " + i));
      api.join(teacher, group, api.person(LEARNER_ROLE));
    }

    // Then
    assertEquals(few, statementsFor(ofClass));
    assertEquals(fewOfLesson, statementsFor(assignmentsOf(lesson)));
  }

  @Test
  void studentsComeByNameAPageAtATimeEqualNamesIncluded() throws Exception {
    // Given
    val group = api.createClass(teacher, "Group");
    for (val name : List.of("Đỗ An", "do an", "Binh", "Chi", "Do An")) {
      student(group, name);
    }
    val id = assign(api.savedLesson(teacher, "Roster"), group);

    // When
    val ids = walk(students(id) + "?first=2", "studentId");
    val names = column(read(students(id)).path("items"), "name");

    // Then
    assertEquals(5, ids.stream().distinct().count());
    assertEquals(column(read(students(id)).path("items"), "studentId"), ids);
    assertEquals(List.of("Binh", "Chi"), names.subList(0, 2));
    assertEquals(List.of("Đỗ An", "do an", "Do An"), names.subList(2, 5));
  }

  @Test
  void studentsAreSearchedAndFilteredAndTheCountsSayWhatTheFiltersReturn() throws Exception {
    // Given: one done, one started, one not started and one who left after starting.
    val group = api.createClass(teacher, "Group");
    val done = student(group, "Đặng Done");
    val started = student(group, "Dang Started");
    student(group, "Idle");
    val gone = student(group, "Dang Gone");
    val id = assign(api.savedLesson(teacher, "Filters"), group);
    progress(id, done, true);
    progress(id, started, false);
    progress(id, gone, false);
    api.remove(teacher, group, gone);

    // When
    val counts = read("/api/video-assignments/" + id).path("rosterCounts");

    // Then
    assertEquals(4, counts.path("total").asInt());
    assertEquals(1, counts.path("formerMembers").asInt());
    assertEquals(2, counts.path("remindable").asInt());
    for (val status :
        List.of(
            "OVERDUE:overdue",
            "NOT_STARTED:notStarted",
            "STARTED:started",
            "QUIZ_MISSED:quizMissed",
            "COMPLETED_LATE:completedLate",
            "COMPLETED:completed")) {
      val parts = status.split(":");
      assertEquals(
          counts.path(parts[1]).asInt(),
          read(students(id) + "?status=" + parts[0]).path("items").size(),
          parts[0]);
    }
    assertEquals(
        List.of("Đặng Done", "Dang Gone", "Dang Started"),
        column(read(students(id) + "?q=dang").path("items"), "name"));
    assertEquals(
        List.of("Dang Gone", "Dang Started"),
        column(read(students(id) + "?q=ĐẶNG&status=STARTED").path("items"), "name"));
    assertEquals(0, read(students(id) + "?q=nobody").path("items").size());
    assertEquals(400, api.get(teacher, students(id) + "?status=GONE").statusCode());
  }

  @Test
  void aReminderWithoutAListReachesEveryoneWhoCanStillDoTheLessonAndAnEmptyListNobody()
      throws Exception {
    // Given
    val group = api.createClass(teacher, "Group");
    val done = student(group, "Done");
    student(group, "Idle");
    val started = student(group, "Started");
    val gone = student(group, "Gone");
    val id = assign(api.savedLesson(teacher, "Remind"), group);
    progress(id, done, true);
    progress(id, started, false);
    progress(id, gone, false);
    api.remove(teacher, group, gone);
    val path = "/api/video-assignments/" + id + "/reminders";

    // When
    val empty = api.post(teacher, path, Map.of("studentIds", List.of(), "text", "Please"));
    val everyone = api.json(api.post(teacher, path, Map.of("text", "Please")), 201);

    // Then
    assertEquals(400, empty.statusCode(), empty.body());
    assertEquals(2, everyone.path("recipientCount").asInt(), everyone.toString());
  }

  @Test
  void anotherTeachersStudentsStayHiddenAndAStudentPageTakesTheSameStatements() throws Exception {
    // Given
    val group = api.createClass(teacher, "Group");
    student(group, "First");
    val id = assign(api.savedLesson(teacher, "Mine"), group);
    val few = statementsFor(students(id));
    val fewDetail = statementsFor("/api/video-assignments/" + id);

    // When
    for (int i = 0; i < 6; i++) {
      progress(id, student(group, "More " + i), false);
    }

    // Then
    assertEquals(few, statementsFor(students(id)));
    assertEquals(fewDetail, statementsFor("/api/video-assignments/" + id));
    assertEquals(404, api.get(api.teacher(), students(id)).statusCode());
    assertEquals(403, api.get(api.person(LEARNER_ROLE), students(id)).statusCode());
    assertEquals(401, http.request(port, "GET", students(id), null, null).statusCode());
    val bad = api.json(api.get(teacher, students(id) + "?after=nonsense"), 400);
    assertEquals("INVALID_CURSOR", bad.path("code").asString());
  }

  private static String students(final String assignmentId) {
    return "/api/video-assignments/" + assignmentId + "/students";
  }

  private LessonApi.Person student(final String classId, final String name) throws Exception {
    val student = api.person(LEARNER_ROLE);
    api.join(teacher, classId, student);
    jdbc.sql("UPDATE users SET display_name = :name WHERE id = :id")
        .param("name", name)
        .param("id", student.id())
        .update();
    return student;
  }

  private void progress(
      final String assignmentId, final LessonApi.Person student, final boolean completed) {
    jdbc.sql(
            """
            INSERT INTO video_assignment_progress
                   (assignment_id, student_id, completed_at, created_at, updated_at)
            VALUES (:assignment, :student, CASE WHEN :completed THEN now() END, now(), now())
            ON CONFLICT (assignment_id, student_id)
            DO UPDATE SET completed_at = EXCLUDED.completed_at
            """)
        .param("assignment", Long.valueOf(assignmentId))
        .param("student", student.id())
        .param("completed", completed)
        .update();
  }

  private static List<String> column(final JsonNode items, final String field) {
    final List<String> values = new ArrayList<>();
    items.forEach(item -> values.add(item.path(field).asString()));
    return values;
  }

  private String assign(final String lessonId, final String classId) throws Exception {
    val opens = clock.instant().truncatedTo(ChronoUnit.MICROS);
    return api.json(
            api.assign(teacher, lessonId, terms(opens, opens.plus(Duration.ofDays(1)), classId)),
            201)
        .path("id")
        .asString();
  }

  /** One field of the rows of every page, following the cursor to the end. */
  private List<String> walk(final String path, final String field) throws Exception {
    final List<String> ids = new ArrayList<>();
    JsonNode page = read(path);
    int pages = 1;
    while (true) {
      ids.addAll(column(page.path("items"), field));
      if (!page.path("hasNext").asBoolean()) {
        break;
      }
      page = read(path + "&after=" + page.path("nextCursor").asString());
      pages++;
    }
    assertTrue(pages > 2, "pages: " + pages);
    return ids;
  }

  private JsonNode read(final String path) throws Exception {
    return api.json(api.get(teacher, path), 200);
  }

  private long statementsFor(final String path) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(path);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }
}
