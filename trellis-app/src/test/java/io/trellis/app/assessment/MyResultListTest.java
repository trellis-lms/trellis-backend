package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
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

/** The pages and totals of a student's exam results. */
@SecurityTestContext
@RequiredArgsConstructor
class MyResultListTest {
  private static final String RESULTS = "/api/me/results";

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
  void theNewestHandInComesFirstAPageAtATimeThoughTimesAreEqual() throws Exception {
    // Given: three at one instant, then two later ones; one exam is never handed in.
    final List<String> expected = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      expected.addFirst(handIn(assign(settings("Same " + i, classId))));
    }
    for (int i = 0; i < 2; i++) {
      clock.advance(Duration.ofMinutes(1));
      expected.addFirst(handIn(assign(settings("Later " + i, classId))));
    }
    assign(settings("Never", classId));

    // When
    final List<String> walked = new ArrayList<>();
    JsonNode page = read(student, RESULTS + "?first=2");
    while (true) {
      page.path("items").forEach(item -> walked.add(item.path("attemptId").asString()));
      if (!page.path("hasNext").asBoolean()) {
        break;
      }
      page = read(student, RESULTS + "?first=2&after=" + page.path("nextCursor").asString());
    }

    // Then
    assertEquals(expected, walked);
    val first = read(student, RESULTS).path("items").get(0);
    assertEquals("Later 1", first.path("name").asString());
    assertEquals("Midterm", first.path("examTitle").asString());
    assertEquals("Class A", first.path("className").asString());
    assertEquals(5, read(student, RESULTS + "/counts").path("handedIn").asInt());
  }

  @Test
  void aScoreShowsOnlyOnceItMayBeSeenAndTheTotalsSayTheSame() throws Exception {
    // Given: one released at once, one that keeps its score until the teacher releases it.
    val open = with(settings("Practice", classId), "mode", "PRACTICE");
    open.put(
        "release",
        Map.of(
            "score", "FINAL",
            "responses", "FINAL",
            "answers", "NEVER",
            "explanations", "NEVER"));
    handIn(assign(open));
    clock.advance(Duration.ofMinutes(1));
    handIn(assign(with(settings("Held", classId), "releaseAtHandIn", false)));

    // When
    val items = read(student, RESULTS).path("items");
    val counts = read(student, RESULTS + "/counts");

    // Then
    val held = items.get(0);
    assertEquals("WAITING", held.path("resultStatus").asString());
    assertTrue(held.path("score").isMissingNode(), held.toString());
    assertTrue(held.path("maxScore").isMissingNode(), held.toString());
    val shown = items.get(1);
    assertEquals("RELEASED", shown.path("resultStatus").asString());
    assertEquals(2, shown.path("maxScore").asInt());
    assertEquals(2, counts.path("handedIn").asInt());
    assertEquals(1, counts.path("waiting").asInt());
    assertEquals(
        shown.path("score").asDouble() / 2, counts.path("averageShare").asDouble(), 0.000_1);
  }

  @Test
  void onlyTheStudentReadsTheirResultsAndABadCursorIsRefused() throws Exception {
    // Given
    handIn(assign(settings("Mine", classId)));
    val other = api.student();
    api.join(teacher, classId, other);

    // When & Then
    assertEquals(0, read(other, RESULTS).path("items").size());
    val none = read(other, RESULTS + "/counts");
    assertEquals(0, none.path("handedIn").asInt());
    assertTrue(none.path("averageShare").isMissingNode());
    for (val route : List.of(RESULTS, RESULTS + "/counts")) {
      assertEquals(403, api.get(teacher, route).statusCode());
      assertEquals(401, http.request(port, "GET", route, null, null).statusCode());
    }
    val bad = api.json(api.get(student, RESULTS + "?after=nonsense"), 400);
    assertEquals("INVALID_CURSOR", bad.path("code").asString());
  }

  @Test
  void aPageAndTheTotalsTakeAsManyStatementsForAFewResultsAsForMany() throws Exception {
    // Given
    handIn(assign(settings("First", classId)));
    val few = statementsFor(RESULTS);
    val fewCounts = statementsFor(RESULTS + "/counts");

    // When
    for (int i = 0; i < 5; i++) {
      clock.advance(Duration.ofMinutes(1));
      handIn(assign(settings("More " + i, classId)));
    }

    // Then
    assertEquals(few, statementsFor(RESULTS));
    assertEquals(fewCounts, statementsFor(RESULTS + "/counts"));
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private String handIn(final JsonNode round) throws Exception {
    val paper = attempts.started(student, round);
    api.json(attempts.handIn(student, paper, List.of()), 200);
    return paper.path("id").asString();
  }

  private JsonNode read(final Person person, final String route) throws Exception {
    return api.json(api.get(person, route), 200);
  }

  private long statementsFor(final String route) throws Exception {
    val statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        read(student, route);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }
}
