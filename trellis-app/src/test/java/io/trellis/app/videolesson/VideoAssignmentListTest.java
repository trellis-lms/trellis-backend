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
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** The pages of a class's and of a lesson's video assignments. */
@SecurityTestContext
@RequiredArgsConstructor
class VideoAssignmentListTest {
  private static final String ASSIGNMENTS = "/api/video-assignments?classId=";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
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
    assertEquals(ofClass, walk(ASSIGNMENTS + group + "&first=2"));
    assertEquals(ofLesson, walk(assignmentsOf(shared) + "?first=2"));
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

  private String assign(final String lessonId, final String classId) throws Exception {
    val opens = clock.instant().truncatedTo(ChronoUnit.MICROS);
    return api.json(
            api.assign(teacher, lessonId, terms(opens, opens.plus(Duration.ofDays(1)), classId)),
            201)
        .path("id")
        .asString();
  }

  /** The ids of every page, following the cursor to the end. */
  private List<String> walk(final String path) throws Exception {
    final List<String> ids = new ArrayList<>();
    JsonNode page = read(path);
    int pages = 1;
    while (true) {
      page.path("items").forEach(item -> ids.add(item.path("id").asString()));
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
