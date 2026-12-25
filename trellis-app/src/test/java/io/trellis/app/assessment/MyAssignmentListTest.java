package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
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
import tools.jackson.databind.JsonNode;

/** A student's to-do list, merged from exams and video lessons, by page and by group. */
@SecurityTestContext
@RequiredArgsConstructor
class MyAssignmentListTest {
  private static final String MINE = "/api/me/assignments";
  private static final List<String> GROUPS = List.of("TO_DO", "AGAIN", "UPCOMING", "DONE");

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final EntityManagerFactory entityManagers;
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
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void bothKindsPageTogetherWithoutGapsOrRepeatsThoughDatesAreEqualOrMissing() throws Exception {
    // Given: exams and lessons due at one instant, and exams with no date.
    final List<String> expected = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      expected.add("EXAM:" + assign(with(window("Dated " + i, -10, 200), "dueAt", at(120))));
    }
    for (int i = 0; i < 3; i++) {
      expected.add("VIDEO:" + video("Lesson " + i, -10, 120));
    }
    for (int i = 0; i < 2; i++) {
      expected.add("EXAM:" + assign(settings("Undated " + i, classId)));
    }

    // When & Then
    assertEquals(expected, walk(""));
    assertEquals(expected, walk("group=TO_DO&"));
    assertEquals(expected, lines(read(student, MINE + "?first=100").path("items")));
  }

  @Test
  void eachGroupHoldsWhatTheStudentCanDoWithItAndTheCountsAgree() throws Exception {
    // Given
    val upcoming = "EXAM:" + assign(window("Upcoming", 30, 100));
    val toDo = "EXAM:" + assign(open("To do"));
    val running = assignRound(with(open("Running"), "maxAttempts", 2));
    val again = assignRound(with(open("Again"), "maxAttempts", 2));
    val handedIn = assignRound(open("Handed in"));
    val missed = "EXAM:" + assign(window("Missed", -20, 5));
    val soon = "VIDEO:" + video("Soon", 30, 100);
    val watching = "VIDEO:" + video("Watching", -10, 100);
    val watched = "VIDEO:" + video("Watched", -10, 100);
    attempts.started(student, running);
    handIn(again);
    handIn(handedIn);
    watch(watched);
    clock.advance(Duration.ofMinutes(6));

    // When
    val counts = read(student, MINE + "/counts");

    // Then
    assertGroup(counts, "toDo", "TO_DO", toDo, id(running), watching);
    assertGroup(counts, "again", "AGAIN", id(again));
    assertGroup(counts, "upcoming", "UPCOMING", upcoming, soon);
    assertGroup(counts, "done", "DONE", id(handedIn), missed, watched);
    val statuses = new ArrayList<String>();
    read(student, MINE + "?group=DONE")
        .path("items")
        .forEach(item -> statuses.add(item.path("status").asString()));
    assertEquals(List.of("HANDED_IN", "HANDED_IN", "MISSED"), statuses.stream().sorted().toList());
    assertEquals(9, walk("").size());
  }

  @Test
  void theListKeepsWhoSeesWhatAndArchivingEndsALesson() throws Exception {
    // Given
    val chosen = "EXAM:" + assign(forStudents(settings("Chosen", classId), student));
    val over = assign(window("Over", -20, 5));
    val lesson = "VIDEO:" + video("Lesson", -10, 2);
    clock.advance(Duration.ofMinutes(6));
    val late = api.student();
    api.join(teacher, classId, late);

    // When & Then: joined after they closed or were due.
    assertEquals(List.of(), lines(read(late, MINE).path("items")));
    assertEquals(0, read(late, MINE + "/counts").path("done").asInt());
    assertEquals(List.of(lesson, "EXAM:" + over, chosen), walk(""));
    val detail = read(teacher, RoundApi.CLASSES + "/" + classId);
    api.json(
        api.command(
            teacher,
            RoundApi.CLASSES + "/" + classId + "/archive",
            detail.path("version").asLong(),
            null),
        200);
    assertEquals(3, read(student, MINE + "/counts").path("done").asInt() + countOf("toDo"));
    assertTrue(lines(read(student, MINE + "?group=DONE").path("items")).contains(lesson));
  }

  @Test
  void onlyTheStudentReadsTheirOwnListAndBadParametersAreRefused() throws Exception {
    // Given
    assign(open("Mine"));

    // When & Then
    assertEquals(0, read(api.student(), MINE).path("items").size());
    for (val path : List.of(MINE, MINE + "/counts")) {
      assertEquals(403, api.get(teacher, path).statusCode());
      assertEquals(401, http.request(port, "GET", path, null, null).statusCode());
    }
    val bad = api.json(api.get(student, MINE + "?after=nonsense"), 400);
    assertEquals("INVALID_CURSOR", bad.path("code").asString());
    assertEquals(400, api.get(student, MINE + "?group=LATER").statusCode());
  }

  @Test
  void aPageAndTheCountsTakeAsManyStatementsForAFewLinesAsForMany() throws Exception {
    // Given
    val round = assignRound(with(open("First"), "maxAttempts", 2));
    handIn(round);
    video("Lesson", -10, 100);
    val few = statementsFor(MINE);
    val fewCounts = statementsFor(MINE + "/counts");

    // When
    for (int i = 0; i < 4; i++) {
      handIn(assignRound(with(open("More " + i), "maxAttempts", 2)));
      video("More lesson " + i, -10, 100);
    }

    // Then
    assertEquals(few, statementsFor(MINE));
    assertEquals(fewCounts, statementsFor(MINE + "/counts"));
  }

  private void assertGroup(
      final JsonNode counts, final String field, final String group, final String... expected)
      throws Exception {
    val found = lines(read(student, MINE + "?group=" + group).path("items"));
    assertEquals(
        List.of(expected).stream().sorted().toList(), found.stream().sorted().toList(), group);
    assertEquals(expected.length, counts.path(field).asInt(), group);
  }

  private int countOf(final String field) throws Exception {
    return read(student, MINE + "/counts").path(field).asInt();
  }

  /** Every line of the pages of two, following the cursor to the end. */
  private List<String> walk(final String query) throws Exception {
    final List<String> found = new ArrayList<>();
    final String base = MINE + "?" + query + "first=2";
    JsonNode page = read(student, base);
    while (true) {
      found.addAll(lines(page.path("items")));
      if (!page.path("hasNext").asBoolean()) {
        return found;
      }
      page = read(student, base + "&after=" + page.path("nextCursor").asString());
    }
  }

  private static List<String> lines(final JsonNode items) {
    final List<String> lines = new ArrayList<>();
    items.forEach(
        item -> lines.add(item.path("kind").asString() + ":" + item.path("id").asString()));
    return lines;
  }

  private static String id(final JsonNode round) {
    return "EXAM:" + round.path("id").asString();
  }

  private JsonNode read(final Person person, final String path) throws Exception {
    return api.json(api.get(person, path), 200);
  }

  private String at(final int minutes) {
    return clock.instant().plus(minutes, ChronoUnit.MINUTES).toString();
  }

  private Map<String, Object> open(final String name) {
    return settings(name, classId);
  }

  private Map<String, Object> window(final String name, final int opens, final int closes) {
    return with(with(settings(name, classId), "opensAt", at(opens)), "closesAt", at(closes));
  }

  private JsonNode assignRound(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private String assign(final Map<String, Object> settings) throws Exception {
    return assignRound(settings).path("id").asString();
  }

  private void handIn(final JsonNode round) throws Exception {
    val paper = attempts.started(student, round);
    api.json(attempts.handIn(student, paper, List.of()), 200);
  }

  private String video(final String title, final int opens, final int due) throws Exception {
    val content = LessonApi.content(title);
    val lesson = api.json(api.post(teacher, "/api/video-lessons", content), 201);
    val id = lesson.path("id").asString();
    api.json(api.command(teacher, "/api/video-lessons/" + id + "/revisions", 1, content), 201);
    val terms =
        Map.of(
            "classIds",
            List.of(classId),
            "opensAt",
            at(opens),
            "dueAt",
            at(due),
            "steps",
            List.of("WATCH"));
    return api.json(api.post(teacher, "/api/video-lessons/" + id + "/assignments", terms), 201)
        .path("id")
        .asString();
  }

  private void watch(final String line) throws Exception {
    val path =
        "/api/me/video-assignments/"
            + line.substring(line.indexOf(':') + 1)
            + "/sentences/0/watched";
    assertEquals(200, http.request(port, "PUT", path, student.token(), null).statusCode());
  }

  private long statementsFor(final String path) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(student, path);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }
}
