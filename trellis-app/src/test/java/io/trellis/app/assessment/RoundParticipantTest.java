package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.CLASSES;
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
import io.trellis.common.text.SearchFold;
import io.trellis.common.time.MutableClock;
import jakarta.persistence.EntityManagerFactory;
import java.net.http.HttpResponse;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Students of a round, reminders, and what a round does to its class. */
@SecurityTestContext
@RequiredArgsConstructor
class RoundParticipantTest {
  private static final String REASON = "Missed the session";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final EntityManagerFactory entityManagers;
  private RoundApi api;
  private Person teacher;
  private Person first;
  private Person second;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithTwoStudentsAndAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    teacher = api.teacher();
    first = api.student();
    second = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, first);
    api.join(teacher, classId, second);
    examId = api.createExam(teacher, "Midterm");
  }

  @Test
  void aStudentOfTwoClassesAppearsOnceAndARemovedOneLosesAccess() throws Exception {
    // Given
    val other = api.createClass(teacher, "Class B");
    api.join(teacher, other, first);
    val round = assign(settings("Both", classId, other));

    // When
    val before = participants(round);
    assertEquals(
        204,
        http.request(
                port,
                "DELETE",
                CLASSES + "/" + classId + "/members/" + second.id(),
                teacher.token(),
                null)
            .statusCode());
    val after = participants(round);

    // Then
    assertEquals(2, before.size());
    assertEquals(2, studentOf(before, first).path("classIds").size());
    assertEquals(1, after.size());
    assertEquals(2, api.json(api.get(teacher, path(round)), 200).path("classes").size());
    assertEquals(1, api.json(api.get(teacher, path(round)), 200).path("participantCount").asInt());
  }

  @Test
  void eachStudentsOpeningAndReminderNameTheirClass() throws Exception {
    // Given: the first student is in both classes, a third only in the second.
    val other = api.createClass(teacher, "Class B");
    val third = api.student();
    api.join(teacher, other, first);
    api.join(teacher, other, third);

    // When
    val round = assign(settings("Named", classId, other));
    api.json(api.post(teacher, path(round) + "/reminders", Map.of("text", "Hi")), 201);

    // Then
    val expected = Map.of(first.id(), "Class A", second.id(), "Class A", third.id(), "Class B");
    assertEquals(expected, classNamesTold(round, "ROUND_OPENED"));
    assertEquals(expected, classNamesTold(round, "REMINDER"));
  }

  @Test
  void aRoundForChosenStudentsNamesTheClassTheTeacherHasThemIn() throws Exception {
    val round = assign(forStudents(settings("Chosen", classId), second));

    assertEquals(Map.of(second.id(), "Class A"), classNamesTold(round, "ROUND_OPENED"));
  }

  @Test
  void restrictingAndRestoringNeedAReasonAndAStudentOfTheRound() throws Exception {
    // Given
    val round = assign(settings("R", classId));
    val who = List.of(first.id().toString());

    // When
    api.json(restrict(round, "restrict", who, " "), 422);
    val restricted = api.json(restrict(round, "restrict", who, REASON), 200).path("items");

    // Then
    assertEquals("RESTRICTED", studentOf(restricted, first).path("status").asString());
    assertEquals(1, restricted.size());
    assertEquals("NOT_STARTED", studentOf(participants(round), second).path("status").asString());
    api.json(restrict(round, "restrict", who, REASON), 409);
    api.json(restrict(round, "restrict", List.of(api.student().id().toString()), REASON), 404);
    val restored = api.json(restrict(round, "restore", who, REASON), 200).path("items");
    assertEquals("NOT_STARTED", studentOf(restored, first).path("status").asString());
    api.json(restrict(round, "restore", who, REASON), 409);
  }

  @Test
  void anAliasIsBoundedAndUniqueInItsRound() throws Exception {
    val round = assign(settings("R", classId));

    api.json(alias(round, first, "a".repeat(40)), 200);
    api.json(alias(round, first, "a".repeat(41)), 422);
    api.json(alias(round, first, "HK"), 200);
    api.json(alias(round, second, "hk"), 422);
  }

  @Test
  void aBlankOrMissingAliasClearsItAndStillNeedsAReason() throws Exception {
    val round = assign(settings("R", classId));

    for (val blank : new String[] {"", "  ", null}) {
      api.json(alias(round, first, "HK"), 200);
      api.json(alias(round, first, blank, " "), 422);
      val items = api.json(alias(round, first, blank), 200).path("items");
      assertTrue(studentOf(items, first).path("alias").isNull());
    }
    api.json(alias(round, second, "HK"), 200);
    api.json(alias(round, first, ""), 200);
  }

  @Test
  void clearingAnAliasNobodyHasKeepsNothingAboutTheStudent() throws Exception {
    val round = assign(settings("R", classId));

    api.json(alias(round, first, null), 200);

    assertEquals(
        0L,
        jdbc.sql("SELECT count(*) FROM exam_round_participant WHERE round_id = :id")
            .param("id", Long.valueOf(round.path("id").asString()))
            .query(Long.class)
            .single());
  }

  @Test
  void aReminderGoesToTheChosenStudentsOfAnOpenRoundOnly() throws Exception {
    // Given
    val round = assign(settings("R", classId));
    val who = List.of(first.id().toString());
    val body = Map.of("studentIds", who, "text", "x".repeat(500));

    // When
    val sent = api.json(api.postWithKey(teacher, path(round) + "/reminders", body, "k1"), 201);
    val again = api.json(api.postWithKey(teacher, path(round) + "/reminders", body, "k1"), 201);

    // Then
    assertEquals(sent.path("id").asString(), again.path("id").asString());
    assertEquals(1, sent.path("recipientCount").asInt());
    assertEquals(1, reminderNotices(round));
    for (val text : List.of("x".repeat(501), "   ")) {
      api.json(
          api.post(teacher, path(round) + "/reminders", Map.of("studentIds", who, "text", text)),
          422);
    }
    api.json(
        api.post(
            teacher,
            path(round) + "/reminders",
            Map.of("studentIds", List.of(api.student().id().toString()), "text", "Hi")),
        404);
    assertEquals(1, reminderNotices(round));
    api.json(api.command(teacher, path(round) + "/close", 2, Map.of("reason", "Done")), 200);
    api.json(api.post(teacher, path(round) + "/reminders", body), 409);
  }

  @Test
  void aReminderWithNoListGoesToEveryoneStillAbleAndAnEmptyListToNobody() throws Exception {
    // Given: more students than one command may name, one handed in, one restricted, one voided.
    val handedIn = api.student();
    val voided = api.student();
    for (val student : List.of(handedIn, voided)) {
      api.join(teacher, classId, student);
    }
    val round = assign(settings("R", classId));
    val attempts = new AttemptApi(api);
    val paper = attempts.started(handedIn, round);
    api.json(attempts.handIn(handedIn, paper, List.of()), 200);
    attempts.started(second, round);
    api.json(restrict(round, "restrict", List.of(first.id().toString()), REASON), 200);
    api.json(restrict(round, "invalidate", List.of(voided.id().toString()), REASON), 200);
    val reminders = path(round) + "/reminders";

    // When & Then: an empty list names nobody.
    api.json(api.post(teacher, reminders, Map.of("studentIds", List.of(), "text", "Hi")), 422);
    assertEquals(0, reminderNotices(round));
    assertEquals(1, counts(round).path("remindable").asInt());

    // When & Then: no list reaches the one still working.
    val sent = api.json(api.post(teacher, reminders, Map.of("text", "Hi")), 201);
    assertEquals(1, sent.path("recipientCount").asInt());
    assertEquals(1, reminderNotices(round));
    api.json(
        api.post(
            teacher,
            reminders,
            Map.of("studentIds", List.of(handedIn.id().toString()), "text", "Hi")),
        409);
  }

  @Test
  void pagesWalkEverySeatOnceByFoldedNameThenSeat() throws Exception {
    // Given: names that differ only by marks or case, and three that are the same.
    val names = List.of("Đào", "dao", "Dung", "Ân", "an", "Mai", "Mai", "Mai", "Bình", "Zed");
    named(first, "Ẩn Danh");
    named(second, "Công");
    val everyone = new ArrayList<Person>(List.of(first, second));
    for (val name : names) {
      val student = named(api.student(), name);
      api.join(teacher, classId, student);
      everyone.add(student);
    }
    val round = assign(settings("R", classId));

    // When
    val walked = new ArrayList<String>();
    var after = "";
    var pages = 0;
    do {
      val page = page(round, "first=5" + after);
      page.path("items").forEach(item -> walked.add(item.path("studentId").asString()));
      after =
          page.path("hasNext").asBoolean() ? "&after=" + page.path("nextCursor").asString() : "";
      pages++;
    } while (!after.isEmpty());

    // Then
    assertEquals(3, pages);
    assertEquals(everyone.size(), walked.size());
    assertEquals(everyone.size(), Set.copyOf(walked).size());
    assertEquals(
        everyone.stream()
            .sorted(
                Comparator.comparing((Person person) -> SearchFold.fold(nameOf(person)))
                    .thenComparing(Person::id))
            .map(person -> person.id().toString())
            .toList(),
        walked);
    assertEquals(1, page(round, "first=0").path("items").size());
    assertEquals(everyone.size(), page(round, "first=1000").path("items").size());
    assertEquals(everyone.size(), page(round, "").path("items").size());

    // And a cursor is a place in the order, whatever the filter; a made-up one is refused.
    val cursor = page(round, "first=5").path("nextCursor").asString();
    val narrowed = page(round, "q=mai&after=" + cursor).path("items");
    assertEquals(3, narrowed.size());
    assertEquals(0, page(round, "q=an&after=" + cursor).path("items").size());
    val refused = api.json(api.get(teacher, path(round) + "/participants?after=nonsense"), 400);
    assertEquals("INVALID_CURSOR", refused.path("code").asString());
    for (val bad : List.of("entry=GUEST", "status=GONE", "paperStatus=NONE")) {
      api.json(api.get(teacher, path(round) + "/participants?" + bad), 400);
    }
  }

  @Test
  void aPageAndTheCountsTakeAsManyStatementsForAFewSeatsAsForMany() throws Exception {
    // Given
    val round = assign(settings("R", classId));
    val attempts = new AttemptApi(api);
    val paper = attempts.started(first, round);
    api.json(attempts.handIn(first, paper, List.of()), 200);
    val list = path(round) + "/participants?first=20";
    val counts = path(round) + "/participants/counts";
    val fewList = statementsFor(list);
    val fewCounts = statementsFor(counts);

    // When
    for (int i = 0; i < 25; i++) {
      api.join(teacher, classId, api.student());
    }

    // Then
    assertEquals(fewList, statementsFor(list));
    assertEquals(fewCounts, statementsFor(counts));
  }

  @Test
  void aClassWithAScheduledOrOpenRoundCannotBeArchived() throws Exception {
    // Given
    val opens = clock.instant().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
    val round =
        assign(
            with(
                with(settings("Tomorrow", classId), "opensAt", opens.toString()),
                "closesAt",
                opens.plusSeconds(3600).toString()));

    // When
    val refused = api.json(archiveClass(), 409);

    // Then
    assertEquals("CLASS_ARCHIVE_BLOCKED", refused.path("code").asString());
    assertEquals("EXAM_ROUND", refused.path("blockers").path(0).path("kind").asString());
    assertEquals(
        round.path("id").asString(), refused.path("blockers").path(0).path("targetId").asString());
    api.json(api.command(teacher, path(round) + "/cancel", 2, Map.of("reason", "Moved")), 200);
    api.json(archiveClass(), 200);
  }

  @RepeatedTest(10)
  void assigningAndArchivingAtOnceNeverLeaveAnOpenRoundInAnArchivedClass() throws Exception {
    // When
    val results =
        race(
            List.of(
                () ->
                    api.post(
                        teacher,
                        ROUNDS,
                        Map.of("questionSetId", examId, "settings", settings("Race", classId))),
                this::archiveClass));

    // Then
    final boolean assigned = results.get(0).statusCode() == 201;
    final boolean archived = results.get(1).statusCode() == 200;
    assertFalse(assigned && archived, results.get(0).body() + results.get(1).body());
    assertEquals(true, assigned || archived);
    assertEquals(
        0L,
        jdbc.sql(
                """
                SELECT count(*) FROM exam_round r
                  JOIN exam_round_class c ON c.round_id = r.id
                  JOIN teaching_class t ON t.id = c.class_id
                 WHERE t.id = :id AND t.archived_at IS NOT NULL AND r.state IN ('SCHEDULED', 'OPEN')
                """)
            .param("id", Long.valueOf(classId))
            .query(Long.class)
            .single());
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
  }

  private JsonNode page(final JsonNode round, final String query) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants?" + query), 200);
  }

  private JsonNode counts(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants/counts"), 200);
  }

  private Person named(final Person person, final String name) {
    jdbc.sql("UPDATE users SET display_name = :name WHERE id = :id")
        .param("name", name)
        .param("id", person.id())
        .update();
    return person;
  }

  private String nameOf(final Person person) {
    return jdbc.sql("SELECT display_name FROM users WHERE id = :id")
        .param("id", person.id())
        .query(String.class)
        .single();
  }

  private long statementsFor(final String path) throws Exception {
    final Statistics statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    try {
      // Background jobs share the factory, so the quietest of a few readings is the request's own.
      long quietest = Long.MAX_VALUE;
      for (int reading = 0; reading < 5; reading++) {
        statistics.clear();
        api.json(api.get(teacher, path), 200);
        quietest = Math.min(quietest, statistics.getPrepareStatementCount());
      }
      return quietest;
    } finally {
      statistics.setStatisticsEnabled(false);
    }
  }

  private HttpResponse<String> archiveClass() throws Exception {
    return api.command(teacher, CLASSES + "/" + classId + "/archive", 1, null);
  }

  private JsonNode participants(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants"), 200).path("items");
  }

  private static JsonNode studentOf(final JsonNode items, final Person student) {
    for (val item : items) {
      if (item.path("studentId").asString().equals(student.id().toString())) {
        return item;
      }
    }
    throw new AssertionError("Student not listed");
  }

  private HttpResponse<String> restrict(
      final JsonNode round, final String verb, final List<String> students, final String reason)
      throws Exception {
    return api.post(
        teacher,
        path(round) + "/participants/" + verb,
        Map.of("studentIds", students, "reason", reason));
  }

  private HttpResponse<String> alias(final JsonNode round, final Person student, final String alias)
      throws Exception {
    return alias(round, student, alias, "Asked for it");
  }

  private HttpResponse<String> alias(
      final JsonNode round, final Person student, final String alias, final String reason)
      throws Exception {
    final Map<String, Object> body = new HashMap<>();
    body.put("alias", alias);
    body.put("reason", reason);
    return http.request(
        port,
        "PUT",
        path(round) + "/participants/" + student.id() + "/alias",
        teacher.token(),
        body);
  }

  private Map<Long, String> classNamesTold(final JsonNode round, final String kind) {
    return jdbc
        .sql(
            """
            SELECT CAST(r.id AS bigint) AS student, e.payload ->> 'context' AS class_name
              FROM outbox_event e,
                   jsonb_array_elements_text(e.payload -> 'recipientIds') AS r(id)
             WHERE e.aggregate_type = 'ExamRound' AND e.aggregate_id = :id
               AND e.payload ->> 'kind' = :kind
            """)
        .param("id", round.path("id").asString())
        .param("kind", kind)
        .query()
        .listOfRows()
        .stream()
        .collect(
            Collectors.toMap(
                row -> (Long) row.get("student"), row -> (String) row.get("class_name")));
  }

  private long reminderNotices(final JsonNode round) {
    return jdbc.sql(
            """
            SELECT count(*) FROM outbox_event
             WHERE aggregate_type = 'ExamRound' AND aggregate_id = :id
               AND payload ->> 'kind' = 'REMINDER'
            """)
        .param("id", round.path("id").asString())
        .query(Long.class)
        .single();
  }

  private static List<HttpResponse<String>> race(final List<Callable<HttpResponse<String>>> racers)
      throws Exception {
    val start = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(racers.size())) {
      val results = new ArrayList<Future<HttpResponse<String>>>();
      for (val racer : racers) {
        results.add(
            pool.submit(
                () -> {
                  start.await();
                  return racer.call();
                }));
      }
      start.countDown();
      val done = new ArrayList<HttpResponse<String>>();
      for (val result : results) {
        done.add(result.get());
      }
      return done;
    }
  }
}
