package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.videolesson.LessonApi;
import io.trellis.assessment.api.TeacherExamHome;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.time.temporal.ChronoUnit;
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

@SecurityTestContext
@RequiredArgsConstructor
class TeacherHomeTest {
  private static final String HOME = "/api/home/teacher";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private final TeacherExamHome examHome;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAClass() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void roundsNeedingAttentionComeMarkingFirstThenRunningThenReadyToRelease() throws Exception {
    // Given
    val essays = attempts.createFullExam(teacher);
    val marking = assignRound(essays, settings("Marking", classId));
    val ready = assignRound(examId, window("Ready", -1, 20));
    assignRound(examId, settings("Running", classId));
    assignRound(examId, window("Later", 600, 900));
    assignRound(examId, window("Over unused", -1, 20));
    val paper = attempts.started(student, marking);
    api.json(
        attempts.handIn(
            student, paper, List.of(AttemptApi.to(paper, "essay", Map.of("text", "Because")))),
        200);
    handIn(ready, student);
    clock.advance(java.time.Duration.ofMinutes(30));

    // When
    val home = read(teacher, HOME);

    // Then
    val rounds = home.path("rounds").path("data");
    assertEquals(1, rounds.path("toGrade").asInt());
    assertEquals(3, rounds.path("live").asInt());
    assertEquals(4, rounds.path("total").asInt());
    assertEquals(
        List.of("Marking", "Later", "Running", "Ready"), texts(rounds.path("items"), "name"));
    val first = rounds.path("items").path(0);
    assertEquals(1, first.path("toGrade").asInt());
    assertEquals(1, first.path("submitted").asInt());
    assertEquals(1, first.path("participants").asInt());
    assertEquals(
        List.of("Class A"),
        first.path("classNames").valueStream().map(JsonNode::asString).toList());
    val last = rounds.path("items").path(3);
    assertEquals(1, last.path("ready").asInt(), last.toString());
    assertEquals(0.0, last.path("averageShare").asDouble());
    val classRow = home.path("classes").path("data").path("items").path(0);
    assertEquals(1, classRow.path("toGrade").asInt());
  }

  @Test
  void runningLessonsListTheMostOverdueAndClassesCountTheirStudents() throws Exception {
    // Given: one lesson late in Class A yet still running in Class B, one with nobody late, one
    // that is over, and an archived class.
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, api.student());
    api.join(teacher, other, student);
    val gone = api.createClass(teacher, "Class C");
    api.command(
        teacher,
        RoundApi.CLASSES + "/" + gone + "/archive",
        read1(RoundApi.CLASSES + "/" + gone).path("version").asLong(),
        null);
    video(teacher, "Fine", classId, 500);
    video(teacher, "Late", classId, 5, other, 500);
    video(teacher, "Over", classId, 5);
    clock.advance(java.time.Duration.ofMinutes(20));

    // When
    val home = read(teacher, HOME);

    // Then
    val lessons = home.path("lessons").path("data");
    assertEquals(2, lessons.path("running").asInt());
    assertEquals(1, lessons.path("overdueStudents").asInt());
    assertEquals(List.of("Late", "Fine"), texts(lessons.path("items"), "title"));
    assertEquals(1, lessons.path("items").path(0).path("overdue").asInt());
    assertEquals(3, lessons.path("items").path(0).path("students").asInt());
    val classes = home.path("classes").path("data");
    assertEquals(2, classes.path("total").asInt());
    assertEquals(2, classes.path("students").asInt());
    assertEquals(List.of("Class B", "Class A"), texts(classes.path("items"), "name"));
    assertEquals(2, classes.path("items").path(0).path("students").asInt());
  }

  @Test
  void onlyTheTeachersOwnThingsAreShownAndALearnerIsRefused() throws Exception {
    // Given
    handIn(assignRound(examId, settings("Mine", classId)), student);
    video(teacher, "Mine too", classId, 500);

    // When
    val home = read(api.teacher(), HOME);

    // Then
    assertEquals(0, home.path("rounds").path("data").path("total").asInt());
    assertEquals(0, home.path("lessons").path("data").path("running").asInt());
    assertEquals(0, home.path("classes").path("data").path("total").asInt());
    assertEquals(403, api.get(student, HOME).statusCode());
    assertEquals(401, http.request(port, "GET", HOME, null, null).statusCode());
  }

  @Test
  void aBlockThatBreaksItsTransactionLeavesTheOthersAnswering() throws Exception {
    // Given
    doAnswer(call -> jdbc.sql("SELECT 1 / 0").query(Integer.class).single())
        .when(examHome)
        .summaryOf(any(), anyInt());

    // When
    val home = api.json(api.get(teacher, HOME), 200);

    // Then
    assertFalse(home.path("rounds").path("available").asBoolean());
    assertTrue(home.path("rounds").path("data").isMissingNode());
    assertTrue(home.path("lessons").path("available").asBoolean());
    val classes = home.path("classes").path("data");
    assertEquals(1, classes.path("total").asInt());
    assertTrue(classes.path("items").path(0).path("toGrade").isNull(), home.toString());
  }

  @Test
  void theHomeTakesAsManyStatementsForOneClassAsForMany() throws Exception {
    // Given
    handIn(assignRound(examId, settings("First", classId)), student);
    video(teacher, "Lesson", classId, 500);
    val few = statementsFor(teacher, HOME);

    // When
    for (int i = 0; i < 4; i++) {
      val more = api.createClass(teacher, "Class " + i);
      val member = api.student();
      api.join(teacher, more, member);
      handIn(assignRound(examId, settings("More " + i, more)), member);
      video(teacher, "More lesson " + i, more, 500);
    }

    // Then
    assertEquals(few, statementsFor(teacher, HOME));
  }

  private JsonNode read1(final String path) throws Exception {
    return api.json(api.get(teacher, path), 200);
  }

  private String video(final Person owner, final String title, final Object... classDue)
      throws Exception {
    val content = LessonApi.content(title);
    val lesson = api.json(api.post(owner, "/api/video-lessons", content), 201);
    val id = lesson.path("id").asString();
    api.json(api.command(owner, "/api/video-lessons/" + id + "/revisions", 1, content), 201);
    String last = null;
    for (int i = 0; i < classDue.length; i += 2) {
      val terms =
          Map.of(
              "classIds",
              List.of(classDue[i]),
              "opensAt",
              at(-10),
              "dueAt",
              at((Integer) classDue[i + 1]),
              "steps",
              List.of("WATCH"));
      last =
          api.json(api.post(owner, "/api/video-lessons/" + id + "/assignments", terms), 201)
              .path("id")
              .asString();
    }
    return last;
  }

  private Map<String, Object> window(final String name, final int opens, final int closes) {
    return with(with(settings(name, classId), "opensAt", at(opens)), "closesAt", at(closes));
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private JsonNode assignRound(final String examId, final Map<String, Object> settings)
      throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private void handIn(final JsonNode round, final Person who) throws Exception {
    val paper = attempts.started(who, round);
    api.json(attempts.handIn(who, paper, List.of()), 200);
  }

  private long statementsFor(final Person person, final String path) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(person, path);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }

  /** The home with every block answered. */
  private JsonNode read(final Person person, final String path) throws Exception {
    val home = api.json(api.get(person, path), 200);
    home.forEach(block -> assertTrue(block.path("available").asBoolean(), home.toString()));
    return home;
  }

  private static List<String> texts(final JsonNode items, final String field) {
    return items.valueStream().map(item -> item.path(field).asString()).toList();
  }
}
