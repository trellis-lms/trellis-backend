package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.essay;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Every score of a teacher's students: who has a row, what it shows and how it is narrowed. */
@SecurityTestContext
@RequiredArgsConstructor
class GradebookApiTest {
  private static final String GRADEBOOK = "/api/gradebook";
  private static final String FIGURES = GRADEBOOK + "/figures";
  private static final String EXPORTS = GRADEBOOK + "/exports";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person an;
  private Person binh;
  private Person chi;
  private String first;
  private String second;
  private String examId;

  @BeforeEach
  void aTeacherWithTwoClasses() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    named(teacher, "Cô Giáo", null);
    an = named(api.student(), "Đặng Văn An", "an");
    binh = named(api.student(), "Bùi Bình", "binh");
    chi = named(api.student(), "Chu 100%_Chi", "chi");
    first = api.createClass(teacher, "Alpha");
    second = api.createClass(teacher, "Beta");
    api.join(teacher, first, an);
    api.join(teacher, first, binh);
    api.join(teacher, second, an);
    api.join(teacher, second, chi);
    examId = api.createExam(teacher, "Two questions");
  }

  @Test
  void rowsFollowTheRosterAndShowThePaperThatCounts() throws Exception {
    // Given
    val round = assign(with(settings("Both", first, second), "maxAttempts", 3));
    val draft = settings("Draft", first);
    api.json(
        api.post(
            teacher, ROUNDS, Map.of("questionSetId", examId, "settings", draft, "draft", true)),
        201);
    val one = handIn(an, round, 1);
    val counted = handIn(an, round, 2);
    val newest = handIn(an, round, 2);
    handIn(binh, round, 0);
    val opening = clock.instant().plus(Duration.ofDays(1));
    val later =
        with(
            with(settings("Later", first), "opensAt", opening.toString()),
            "closesAt",
            opening.plus(Duration.ofDays(1)).toString());
    assign(later);
    jdbc.sql(
            "INSERT INTO exam_round_participant (round_id, student_id, restricted_at, created_at)"
                + " VALUES (:round, :student, now(), now())")
        .param("round", Long.valueOf(id(round)))
        .param("student", chi.id())
        .update();

    // When
    val rows = rows("");

    // Then
    assertEquals(List.of("Bùi Bình", "Đặng Văn An"), texts(rows, "name"));
    val of = rows.get(1);
    assertEquals(first, of.path("classId").asString());
    assertEquals("Alpha", of.path("className").asString());
    assertEquals("HANDED_IN", of.path("handInStatus").asString());
    assertEquals("READY", of.path("markingStatus").asString());
    assertNumber("10", of.path("scoreOutOfTen"));
    assertFalse(counted.equals(one));
    assertEquals(counted, of.path("attemptId").asString(), "the earlier of the highest");
    assertTrue(of.path("email").asString().endsWith(".example.test"));
    assertEquals(second, rows("?classId=" + second).getFirst().path("classId").asString());
    jdbc.sql("UPDATE exam_grade SET pending_count = 1 WHERE attempt_id = :attempt")
        .param("attempt", Long.valueOf(newest))
        .update();
    val waiting = rows("?q=dang").getFirst();
    assertEquals("TO_MARK", waiting.path("markingStatus").asString());
    assertEquals(newest, waiting.path("attemptId").asString(), "the newest opens while it waits");
  }

  @Test
  void aVoidedStudentAndOtherTeachersSeeNothing() throws Exception {
    // Given
    val round = assign(forStudents(settings("Chosen"), an, chi));
    jdbc.sql(
            "INSERT INTO exam_round_participant (round_id, student_id, invalidated_at, created_at)"
                + " VALUES (:round, :student, now(), now())")
        .param("round", Long.valueOf(id(round)))
        .param("student", chi.id())
        .update();

    // When
    val mine = rows("");
    val others = api.json(api.get(api.teacher(), GRADEBOOK), 200);

    // Then
    assertEquals(List.of("Đặng Văn An"), texts(mine, "name"));
    assertEquals("NOT_HANDED_IN", mine.getFirst().path("handInStatus").asString());
    assertTrue(mine.getFirst().path("score").isNull());
    assertEquals("Alpha", mine.getFirst().path("className").asString());
    assertEquals("Beta", rows("?classId=" + second).getFirst().path("className").asString());
    assertEquals(0, others.path("items").size());
    assertEquals(403, api.get(an, GRADEBOOK).statusCode());
    assertEquals(403, api.get(an, FIGURES).statusCode());
    assertEquals(403, api.post(an, EXPORTS, Map.of()).statusCode());
  }

  @Test
  void statusesFollowTheGradeAndTheRelease() throws Exception {
    // Given
    val essayExam =
        api.json(api.post(teacher, AssessmentApi.EXAMS, essayExam("Essay only")), 201)
            .path("id")
            .asString();
    val waiting = assign(essayExam, settings("Waiting", first));
    val attempt = attempts.started(an, waiting);
    api.json(
        attempts.handIn(
            an, attempt, List.of(AttemptApi.to(attempt, "why", Map.of("text", "Because")))),
        200);
    val marked = assign(settings("Marked", first));
    val changed = handIn(an, marked, 2);
    val released = handIn(binh, marked, 1);
    release(changed);
    release(released);
    regrade(changed, new BigDecimal("1.50"));

    // When
    val toMark = rows("?status=TO_MARK");
    val differs = rows("?status=CHANGED");
    val same = rows("?status=RELEASED");

    // Then
    assertEquals(1, toMark.size());
    assertTrue(toMark.getFirst().path("score").isNull());
    assertTrue(toMark.getFirst().path("scoreOutOfTen").isNull());
    assertEquals(attempt.path("id").asString(), toMark.getFirst().path("attemptId").asString());
    assertEquals(changed, differs.getFirst().path("attemptId").asString());
    assertNumber("7.5", differs.getFirst().path("scoreOutOfTen"));
    assertEquals(released, same.getFirst().path("attemptId").asString());
    val figures = api.json(api.get(teacher, FIGURES), 200);
    assertEquals(4, figures.path("rows").asInt());
    assertEquals(3, figures.path("handedIn").asInt());
    assertEquals(1, figures.path("waiting").asInt());
    assertNumber("6.25", figures.path("average"));
    assertNumber("7.5", figures.path("highest"));
    assertNumber("5", figures.path("lowest"));
    val none = api.json(api.get(teacher, FIGURES + "?status=LATE"), 200);
    assertEquals(0, none.path("rows").asInt());
    assertTrue(none.path("average").isNull());
  }

  @Test
  void anOverduePaperNotYetStoredCountsAsHandedInWithoutAScore() throws Exception {
    // Given
    val round = assign(settings("Timed", first));
    val attempt = attempts.started(an, round);
    assertEquals("NOT_HANDED_IN", rows("?q=an@").getFirst().path("handInStatus").asString());

    // When
    clock.advance(Duration.ofMinutes(31));
    val row = rows("?q=an@").getFirst();

    // Then
    assertEquals("HANDED_IN", row.path("handInStatus").asString());
    assertFalse(row.path("handedInAt").isNull());
    assertTrue(row.path("markingStatus").isNull());
    assertTrue(row.path("score").isNull());
    assertEquals(attempt.path("id").asString(), row.path("attemptId").asString());
  }

  @Test
  void eachFilterNarrowsTheRows() throws Exception {
    // Given
    val due = clock.instant().plus(Duration.ofHours(1));
    val windowed =
        with(
            with(
                with(
                    with(settings("Due", first), "opensAt", clock.instant().toString()),
                    "closesAt",
                    due.plus(Duration.ofHours(1)).toString()),
                "dueAt",
                due.toString()),
            "latePolicy",
            "UNTIL_CLOSE");
    val round = assign(windowed);
    handIn(an, round, 2);
    clock.advance(Duration.ofMinutes(90));
    handIn(binh, round, 1);
    val other = assign(settings("Other", second));
    val between = clock.instant().minus(Duration.ofMinutes(45));

    // When & Then
    assertEquals(4, rows("").size());
    assertEquals(2, rows("?q=dang").size());
    assertEquals(2, rows("?q=" + encoded("ĐẶNG VĂN")).size());
    assertEquals(1, rows("?q=" + encoded("100%_")).size());
    assertEquals(0, rows("?q=" + encoded("100%x")).size());
    assertEquals(0, rows("?q=" + encoded("B_i")).size());
    assertEquals(2, rows("?classId=" + first).size());
    assertEquals(2, rows("?classId=" + second).size());
    assertEquals(0, rows("?classId=nothing").size());
    assertEquals(2, rows("?roundId=" + id(other)).size());
    assertEquals(2, rows("?status=HANDED_IN").size());
    assertEquals(List.of("Bùi Bình"), texts(rows("?status=LATE"), "name"));
    assertEquals(2, rows("?status=NOT_HANDED_IN").size());
    assertEquals(2, rows("?status=READY").size());
    assertEquals(1, rows("?minScore=5.01").size());
    assertEquals(1, rows("?maxScore=5").size());
    assertEquals(2, rows("?minScore=5&maxScore=10").size());
    assertEquals(1, rows("?handedInFrom=" + between).size());
    assertEquals(1, rows("?handedInTo=" + between).size());
  }

  @Test
  void aBadCursorOrFilterIsRefused() throws Exception {
    for (val path :
        List.of(
            "?after=nonsense",
            "?status=SOMETIMES",
            "?minScore=8&maxScore=2",
            "?maxScore=11",
            "?minScore=high",
            "?handedInFrom=yesterday",
            "?handedInTo=%2B1000000-01-01T00:00:00Z")) {
      assertEquals(400, api.get(teacher, GRADEBOOK + path).statusCode(), path);
    }
    assertEquals(400, api.get(teacher, FIGURES + "?minScore=8&maxScore=2").statusCode());
    assertEquals(400, api.post(teacher, EXPORTS, Map.of("status", "SOMETIMES")).statusCode());
  }

  @Test
  void pagesMeetAndTakeAsManyStatementsForOneRowAsForAHundred() throws Exception {
    // Given
    val one = assign(forStudents(settings("One"), an));
    val alone = statementsFor("?first=100&roundId=" + id(one));
    val many = assign(forStudents(settings("Many"), an));
    for (int i = 0; i < 99; i++) {
      val student = named(api.student(), "Student %02d".formatted(i % 10), "s" + i);
      jdbc.sql("INSERT INTO exam_round_student (round_id, student_id) VALUES (:round, :student)")
          .param("round", Long.valueOf(id(many)))
          .param("student", student.id())
          .update();
    }
    assertEquals(100, rows("?first=100&roundId=" + id(many)).size());
    assertEquals(alone, statementsFor("?first=100&roundId=" + id(many)));

    // When
    val seen = new ArrayList<String>();
    var after = "";
    do {
      val page = api.json(api.get(teacher, GRADEBOOK + "?first=7" + after), 200);
      page.path("items")
          .forEach(
              row ->
                  seen.add(
                      row.path("roundId").asString() + "/" + row.path("studentId").asString()));
      after =
          page.path("hasNext").asBoolean() ? "&after=" + page.path("nextCursor").asString() : null;
    } while (after != null);

    // Then
    val whole = new ArrayList<String>();
    rows("?first=100&roundId=" + id(many))
        .forEach(
            row ->
                whole.add(row.path("roundId").asString() + "/" + row.path("studentId").asString()));
    whole.add(id(one) + "/" + an.id());
    assertEquals(101, seen.size());
    assertEquals(seen.stream().distinct().toList(), seen);
    assertEquals(whole.stream().sorted().toList(), seen.stream().sorted().toList());
  }

  @Test
  void anExportHoldsWhatTheFiguresCountAndIsAudited() throws Exception {
    // Given
    val round = assign(settings("Exported", first, second));
    handIn(an, round, 2);
    val figures = api.json(api.get(teacher, FIGURES + "?roundId=" + id(round)), 200);

    // When
    val export =
        api.json(
            api.post(teacher, EXPORTS, Map.of("roundId", id(round), "q", "example.test")), 200);

    // Then
    assertEquals(figures.path("rows").asInt(), export.path("rows").size());
    assertEquals("Cô Giáo", export.path("teacherName").asString());
    assertEquals(
        clock.instant().atOffset(ZoneOffset.UTC).toInstant(),
        Instant.parse(export.path("exportedAt").asString()));
    assertEquals(
        List.of("rows=3 filters=q,roundId"),
        jdbc.sql(
                "SELECT aggregate_id FROM audit_event"
                    + " WHERE action = 'gradebook.exported' AND actor_id = :actor")
            .param("actor", teacher.id().toString())
            .query(String.class)
            .list());
  }

  @Test
  void anExportOfMoreRowsThanAFileMayHoldIsRefused() throws Exception {
    // Given
    val round = assign(forStudents(settings("Huge"), an));
    jdbc.sql(
            "INSERT INTO exam_round_student (round_id, student_id)"
                + " SELECT :round, 900000000000 + n FROM generate_series(1, 5000) AS n")
        .param("round", Long.valueOf(id(round)))
        .update();

    // When
    val tooMany = api.post(teacher, EXPORTS, Map.of("roundId", id(round)));
    jdbc.sql("DELETE FROM exam_round_student WHERE round_id = :round AND student_id = :student")
        .param("round", Long.valueOf(id(round)))
        .param("student", an.id())
        .update();
    val allowed = api.post(teacher, EXPORTS, Map.of("roundId", id(round)));

    // Then
    assertEquals(422, tooMany.statusCode());
    assertEquals(200, allowed.statusCode());
    jdbc.sql("DELETE FROM exam_round_student WHERE round_id = :round")
        .param("round", Long.valueOf(id(round)))
        .update();
  }

  private static void assertNumber(final String expected, final JsonNode actual) {
    assertEquals(0, new BigDecimal(expected).compareTo(actual.decimalValue()), actual.toString());
  }

  private long statementsFor(final String query) throws Exception {
    final Statistics statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      return LongStream.range(0, 5)
          .map(
              attempt -> {
                statistics.clear();
                try {
                  rows(query);
                } catch (Exception failed) {
                  throw new IllegalStateException(failed);
                }
                return statistics.getPrepareStatementCount();
              })
          .min()
          .orElseThrow();
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }

  private List<JsonNode> rows(final String query) throws Exception {
    final List<JsonNode> rows = new ArrayList<>();
    api.json(api.get(teacher, GRADEBOOK + query), 200).path("items").forEach(rows::add);
    return rows;
  }

  private static List<String> texts(final List<JsonNode> rows, final String field) {
    return rows.stream().map(row -> row.path(field).asString()).toList();
  }

  private static String encoded(final String text) {
    return URLEncoder.encode(text, StandardCharsets.UTF_8);
  }

  private static String id(final JsonNode round) {
    return round.path("id").asString();
  }

  private Person named(final Person person, final String name, final String mailbox) {
    jdbc.sql("UPDATE users SET display_name = :name, email = :email WHERE id = :id")
        .param("name", name)
        .param("email", mailbox == null ? null : mailbox + "@example.test", java.sql.Types.VARCHAR)
        .param("id", person.id())
        .update();
    // Addresses are unique across the shared database.
    if (mailbox != null) {
      jdbc.sql("UPDATE users SET email = :email WHERE id = :id")
          .param("email", mailbox + "@" + person.id() + ".example.test")
          .param("id", person.id())
          .update();
    }
    return person;
  }

  private static Map<String, Object> essayExam(final String title) {
    final Map<String, Object> exam = new HashMap<>(exam(title, written(2, essay("why"))));
    exam.put("essayRubricLabel", "Rubric");
    return exam;
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return assign(examId, settings);
  }

  private JsonNode assign(final String questionSetId, final Map<String, Object> settings)
      throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of(
                "questionSetId",
                questionSetId,
                "settings",
                with(settings, "releaseAtHandIn", false))),
        201);
  }

  /** A paper of the two-question exam with that many right answers. */
  private String handIn(final Person student, final JsonNode round, final int right)
      throws Exception {
    final JsonNode attempt = attempts.started(student, round);
    final List<Object> answers = new ArrayList<>();
    for (final String prompt : List.of("one", "two")) {
      final String choice = answers.size() < right ? "A" : "B";
      answers.add(AttemptApi.to(attempt, prompt, Map.of("optionIds", List.of(choice))));
    }
    final HttpResponse<String> handedIn = attempts.handIn(student, attempt, answers);
    api.json(handedIn, 200);
    return attempt.path("id").asString();
  }

  private void release(final String attemptId) {
    jdbc.sql(
            """
            INSERT INTO exam_release (attempt_id, number, grade_id, score_release,
              responses_release, answers_release, explanations_release, threshold,
              hide_incorrect_answers, created_at)
            SELECT attempt_id, 1, id, 'FINAL', 'NEVER', 'NEVER', 'NEVER', 0, FALSE, now()
              FROM exam_grade WHERE attempt_id = :attempt AND number = 1
            """)
        .param("attempt", Long.valueOf(attemptId))
        .update();
  }

  private void regrade(final String attemptId, final BigDecimal score) {
    jdbc.sql(
            """
            INSERT INTO exam_grade (attempt_id, number, score, max_score, pending_count, created_at)
            SELECT attempt_id, 2, :score, max_score, 0, now()
              FROM exam_grade WHERE attempt_id = :attempt AND number = 1
            """)
        .param("score", score)
        .param("attempt", Long.valueOf(attemptId))
        .update();
  }
}
