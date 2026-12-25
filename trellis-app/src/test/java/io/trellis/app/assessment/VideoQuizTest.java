package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.videolesson.LessonApi;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** A video lesson that ends with an exam, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoQuizTest {
  private static final String ASSIGNMENTS = "/api/video-assignments/";
  private static final String MINE = "/api/me/video-assignments/";
  private static final String TO_DO = "/api/me/assignments";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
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
    examId = api.createExam(teacher, "Quiz");
  }

  @Test
  void theLessonFinishesWhenTheExamIsHandedInAndTheFirstPaperDatesIt() throws Exception {
    // Given: steps done in time.
    val round = round(with(settings("Quiz round", classId), "maxAttempts", 2));
    val id = assigned(round, 60);
    val watched = watch(id);
    assertTrue(watched.path("finishedAt").isNull(), watched.toString());
    assertEquals("WAITING", watched.path("quiz").path("state").asString());
    assertEquals("Quiz round", watched.path("quiz").path("name").asString());
    assertEquals("IN_PROGRESS", toDo().path("status").asString());

    // When: the exam is handed in after the due date, then once more later.
    clock.advance(Duration.ofMinutes(61));
    handIn(round);
    val first = mine(id);
    clock.advance(Duration.ofMinutes(5));
    handIn(round);
    val second = mine(id);

    // Then
    assertEquals(at(-5), first.path("finishedAt").asString());
    assertEquals(first.path("finishedAt").asString(), second.path("finishedAt").asString());
    assertTrue(second.path("late").asBoolean());
    val row = students(id).get(0);
    assertEquals("COMPLETED_LATE", row.path("status").asString());
    assertEquals("HANDED_IN", row.path("quiz").asString());
    assertEquals("Quiz round", detail(id).path("summary").path("quiz").path("name").asString());
    assertEquals("HANDED_IN", toDo().path("status").asString());
  }

  @Test
  void anExamClosedWithoutAHandInIsMissedAndBlocksNothing() throws Exception {
    // Given
    val round = round(settings("Quiz round", classId));
    val id = assigned(round, 60);
    watch(id);

    // When
    api.json(api.command(teacher, path(round) + "/close", 2, Map.of("reason", "Bell")), 200);

    // Then
    assertEquals("QUIZ_MISSED", students(id).get(0).path("status").asString());
    assertEquals(0, detail(id).path("summary").path("overdue").asInt());
    assertEquals("MISSED", mine(id).path("quiz").path("state").asString());
    assertEquals("MISSED", toDo().path("status").asString());
    assertCode(
        api.post(
            teacher,
            ASSIGNMENTS + id + "/reminders",
            Map.of("studentIds", List.of(student.id().toString()), "text", "hi")),
        409,
        "VIDEO_ASSIGNMENT_ALL_FINISHED");
    val detail = api.json(api.get(teacher, RoundApi.CLASSES + "/" + classId), 200);
    val archived =
        api.command(
            teacher,
            RoundApi.CLASSES + "/" + classId + "/archive",
            detail.path("version").asLong(),
            null);
    assertEquals(200, archived.statusCode(), archived.body());
  }

  @Test
  void voidedPapersNoLongerCountAsHandedIn() throws Exception {
    // Given
    val round = round(settings("Quiz round", classId));
    val id = assigned(round, 60);
    watch(id);
    handIn(round);
    assertEquals("HANDED_IN", mine(id).path("quiz").path("state").asString());

    // When
    bar(round, "invalidate");

    // Then
    val progress = mine(id);
    assertEquals("MISSED", progress.path("quiz").path("state").asString());
    assertTrue(progress.path("finishedAt").isNull(), progress.toString());
    assertEquals("QUIZ_MISSED", students(id).get(0).path("status").asString());
    assertEquals("MISSED", toDo().path("status").asString());
  }

  @Test
  void barringAStudentAfterTheHandInKeepsIt() throws Exception {
    // Given
    val round = round(settings("Quiz round", classId));
    val id = assigned(round, 60);
    watch(id);
    handIn(round);

    // When
    bar(round, "restrict");

    // Then
    assertEquals("HANDED_IN", mine(id).path("quiz").path("state").asString());
    assertEquals("COMPLETED", students(id).get(0).path("status").asString());
  }

  private void bar(final JsonNode round, final String how) throws Exception {
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/" + how,
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Because")),
        200);
  }

  @Test
  void aCancelledExamCompletesTheLessonAtOnce() throws Exception {
    // Given
    val round = round(settings("Quiz round", classId));
    val id = assigned(round, 60);
    watch(id);

    // When
    api.json(api.command(teacher, path(round) + "/cancel", 2, Map.of("reason", "Off")), 200);

    // Then
    val progress = mine(id);
    assertEquals("NONE", progress.path("quiz").path("state").asString());
    assertEquals(progress.path("completedAt").asString(), progress.path("finishedAt").asString());
    assertEquals("COMPLETED", students(id).get(0).path("status").asString());
  }

  @Test
  void onlyTheTeachersOwnExamForEveryClassAndStillToBeTakenCanEndALesson() throws Exception {
    // Given
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, api.student());
    val lesson = lesson();
    val stranger = api.teacher();
    val strangerClass = api.createClass(stranger, "Theirs");
    api.join(stranger, strangerClass, api.student());
    val strangerExam = api.createExam(stranger, "Theirs");
    val foreign =
        api.json(
            api.post(
                stranger,
                ROUNDS,
                Map.of("questionSetId", strangerExam, "settings", settings("F", strangerClass))),
            201);
    val oneClass = round(settings("One class", classId));
    val chosen = round(forStudents(settings("Chosen", classId), student));
    val closed = round(settings("Closed", classId));
    api.json(api.command(teacher, path(closed) + "/close", 2, Map.of("reason", "Bell")), 200);
    val draft =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of(
                    "questionSetId",
                    examId,
                    "settings",
                    settings("Draft", classId),
                    "draft",
                    true)),
            201);

    // Then
    assertCode(
        assign(lesson, foreign.path("id").asString(), 60, classId),
        404,
        "VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND");
    assertCode(assign(lesson, "nope", 60, classId), 404, "VIDEO_ASSIGNMENT_QUIZ_NOT_FOUND");
    for (val refused :
        List.of(
            assign(lesson, oneClass.path("id").asString(), 60, classId, other),
            assign(lesson, chosen.path("id").asString(), 60, classId),
            assign(lesson, closed.path("id").asString(), 60, classId))) {
      assertCode(refused, 409, "VIDEO_ASSIGNMENT_QUIZ_NOT_USABLE");
    }
    api.json(assign(lesson, draft.path("id").asString(), 60, classId), 201);
  }

  private JsonNode round(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  /** A lesson of one key sentence, only watched. */
  private String lesson() throws Exception {
    val content = LessonApi.content("Lesson");
    val id = api.json(api.post(teacher, "/api/video-lessons", content), 201).path("id").asString();
    val saved = api.command(teacher, "/api/video-lessons/" + id + "/revisions", 1, content);
    assertEquals(201, saved.statusCode(), saved.body());
    return id;
  }

  private HttpResponse<String> assign(
      final String lessonId, final String roundId, final int due, final String... classIds)
      throws Exception {
    val terms = new HashMap<String, Object>();
    terms.put("classIds", List.of(classIds));
    terms.put("opensAt", at(0));
    terms.put("dueAt", at(due));
    terms.put("steps", List.of("WATCH"));
    terms.put("quizRoundId", roundId);
    return api.post(teacher, "/api/video-lessons/" + lessonId + "/assignments", terms);
  }

  private String assigned(final JsonNode round, final int due) throws Exception {
    return api.json(assign(lesson(), round.path("id").asString(), due, classId), 201)
        .path("id")
        .asString();
  }

  private JsonNode watch(final String id) throws Exception {
    return api.json(
        http.request(port, "PUT", MINE + id + "/sentences/0/watched", student.token(), null), 200);
  }

  private void handIn(final JsonNode round) throws Exception {
    val attempt = attempts.started(student, round);
    api.json(attempts.handIn(student, attempt, null), 200);
  }

  private JsonNode mine(final String id) throws Exception {
    return api.json(api.get(student, MINE + id), 200).path("progress");
  }

  private JsonNode detail(final String id) throws Exception {
    return api.json(api.get(teacher, ASSIGNMENTS + id), 200);
  }

  private JsonNode students(final String id) throws Exception {
    return api.json(api.get(teacher, ASSIGNMENTS + id + "/students"), 200).path("items");
  }

  private JsonNode toDo() throws Exception {
    for (val item : api.json(api.get(student, TO_DO), 200).path("items")) {
      if (item.path("kind").asString().equals("VIDEO")) {
        return item;
      }
    }
    throw new AssertionError("No video item");
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private void assertCode(
      final HttpResponse<String> response, final int status, final String code) {
    assertEquals(status, response.statusCode(), response.body());
    assertTrue(response.body().contains(code), response.body());
  }
}
