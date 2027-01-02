package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.api.event.PracticeRunRecordedV1;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.events.consumer.EventHandler;
import io.trellis.platform.events.consumer.InboundEvent;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** A student's own practice sets and runs against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class PracticeSetApiTest {
  private static final String SETS = "/api/me/practice-sets";
  private static final String STUDY_SETTINGS = "/api/video-study/me/settings";
  private static final String STREAK = "/api/review/progress";
  private static final String ZONE = "Asia/Ho_Chi_Minh";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final List<EventHandler<?>> handlers;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
  }

  @Test
  void onlyItsAuthorReachesASetAndItsRuns() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val otherStudent = api.person(LEARNER_ROLE);
    val teacher = api.teacherWhoAlsoLearns();
    val teacherOnly = api.teacher();
    val id = create(author, "Mine", "q1").path("id").asString();
    val path = SETS + "/" + id;

    // When & Then
    for (val stranger : List.of(otherStudent, teacher)) {
      assertEquals(404, api.get(stranger, path).statusCode());
      assertEquals(404, api.get(stranger, path + "/progress").statusCode());
      assertEquals(404, api.put(stranger, path, 1, content("Changed", "q1")).statusCode());
      assertEquals(
          404, run(stranger, id, "run-x", PracticeRunMode.QUIZ, List.of(), null).statusCode());
      assertEquals(
          404, api.post(stranger, path + "/questions/1/check", Map.of("typed", "x")).statusCode());
      assertEquals(404, delete(stranger, path).statusCode());
      assertEquals(0, read(stranger, SETS).path("items").size());
    }
    assertEquals(403, api.get(teacherOnly, path).statusCode());
    assertEquals(401, api.get(null, path).statusCode());
    assertEquals("Mine", read(author, path).path("title").asString());
  }

  @Test
  void editingAQuestionStartsOnlyThatQuestionOver() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val created = create(author, "Capitals", "q1", "q2", "q3");
    val id = created.path("id").asString();
    val ids = ids(created);
    run(
        author,
        id,
        "first",
        PracticeRunMode.RACE,
        List.of(verdict(ids.get(0), true), verdict(ids.get(1), false), verdict(ids.get(2), false)),
        clock.instant().minusSeconds(60));
    run(
        author,
        id,
        "second",
        PracticeRunMode.RACE,
        List.of(verdict(ids.get(0), true), verdict(ids.get(0), true), verdict(ids.get(2), false)),
        null);

    // When
    val saved =
        http.assertJsonBody(
            api.put(author, SETS + "/" + id, 1, content("Capitals", "q3", "q2 edited", "q1")), 200);
    val progress = read(author, SETS + "/" + id + "/progress");
    val row = read(author, SETS).path("items").get(0);
    val summary = read(author, SETS + "/summary");

    // Then
    assertEquals(List.of(ids.get(2), "4", ids.get(0)), ids(saved));
    assertEquals(List.of("MISSED", "NEW", "KNOWN"), field(progress.path("questions"), "state"));
    assertEquals(1, progress.path("mastered").asInt());
    assertEquals(20, progress.path("best").asInt());
    assertEquals(10, progress.path("lastChange").asInt());
    assertEquals(List.of(ids.get(2)), field(progress.path("weak"), "id"));
    assertEquals(2, progress.path("weak").get(0).path("misses").asInt());
    assertEquals(1, row.path("mastered").asInt());
    assertEquals(3, row.path("questionCount").asInt());
    assertEquals(20, row.path("bestScore").asInt());
    assertEquals(1, summary.path("sets").asInt());
    assertEquals(1, summary.path("mastered").asInt());
    assertEquals(3, summary.path("total").asInt());
    assertEquals(412, api.put(author, SETS + "/" + id, 1, content("Stale", "q1")).statusCode());
  }

  @Test
  void aRunSentTwiceIsStoredAndAnnouncedOnce() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val created = create(author, "Once", "q1");
    val id = created.path("id").asString();
    val answers = List.of(verdict(ids(created).getFirst(), true));
    val runId = UUID.randomUUID().toString();

    // When
    try (val pool = Executors.newVirtualThreadPerTaskExecutor()) {
      Stream.generate(
              () -> CompletableFuture.supplyAsync(() -> status(author, id, runId, answers), pool))
          .limit(5)
          .toList()
          .forEach(sent -> assertEquals(200, sent.join()));
    }
    val reused =
        run(
            author,
            id,
            runId,
            PracticeRunMode.RACE,
            List.of(verdict(ids(created).getFirst(), false)),
            null);

    // Then
    assertEquals(409, reused.statusCode(), reused.body());
    assertEquals(1, count("self_study_run", "set_id", id));
    assertEquals(
        1,
        jdbc.sql(
                "SELECT count(*) FROM outbox_event WHERE event_type ="
                    + " 'assessment.practice-run.recorded' AND payload ->> 'practiceSetId' = :id")
            .param("id", id)
            .query(Integer.class)
            .single());
    assertEquals(10, read(author, SETS + "/" + id).path("bestScore").asInt());
  }

  @Test
  void aRunThatCannotBeAnnouncedIsNotStoredAndTheSameRunSentAgainIs() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val created = create(author, "All or nothing", "q1");
    val id = created.path("id").asString();
    val answers = List.of(verdict(ids(created).getFirst(), true));
    jdbc.sql(
            "CREATE FUNCTION refuse_run_notice() RETURNS trigger LANGUAGE plpgsql AS"
                + " $$ BEGIN RAISE EXCEPTION 'refused'; END $$")
        .update();

    // When
    final HttpResponse<String> failed;
    try {
      jdbc.sql(
              "CREATE TRIGGER refuse_run_notice BEFORE INSERT ON outbox_event FOR EACH ROW"
                  + " WHEN (NEW.payload ->> 'practiceSetId' = '%s')".formatted(Long.parseLong(id))
                  + " EXECUTE FUNCTION refuse_run_notice()")
          .update();
      failed = run(author, id, "once", PracticeRunMode.RACE, answers, null);
    } finally {
      jdbc.sql("DROP FUNCTION refuse_run_notice() CASCADE").update();
    }

    // Then
    assertTrue(failed.statusCode() >= 500, failed.body());
    assertEquals(0, count("self_study_run", "set_id", id));
    assertTrue(read(author, SETS + "/" + id).path("bestScore").isNull());
    assertEquals(200, run(author, id, "once", PracticeRunMode.RACE, answers, null).statusCode());
    assertEquals(1, count("self_study_run", "set_id", id));
  }

  @Test
  void aRunCountsTheStudyDayItHappenedOnInTheLearnersZone() throws Exception {
    // Given
    val zone = ZoneId.of(ZONE);
    val today = LocalDate.now(zone);
    clock.set(at(today, 12, 0, zone));
    val author = api.person(LEARNER_ROLE);
    http.assertJsonBody(
        http.request(port, "PUT", STUDY_SETTINGS, author.token(), Map.of("timeZone", ZONE)), 200);
    val created = create(author, "Streak", "q1");
    val id = created.path("id").asString();
    val answers = List.of(verdict(ids(created).getFirst(), true));

    // When: two days ago before midnight, then 03:30 after it, both the same study day
    run(author, id, "evening", PracticeRunMode.QUIZ, answers, at(today.minusDays(2), 23, 30, zone));
    run(author, id, "night", PracticeRunMode.QUIZ, answers, at(today.minusDays(1), 3, 30, zone));
    run(author, id, "morning", PracticeRunMode.QUIZ, answers, at(today.minusDays(1), 4, 30, zone));

    // The shared context keeps the relay off, so the announced events go to the consumer by hand,
    // each twice as a redelivery would, and on a later day than the runs.
    clock.set(at(today, 13, 0, zone));
    deliver(id);
    deliver(id);

    // Then
    assertEquals(2, read(author, STREAK).path("streak").asInt());
    assertEquals(
        List.of(today.minusDays(2), today.minusDays(1)),
        jdbc.sql(
                "SELECT d.study_date FROM practice_study_day d JOIN video_learner l"
                    + " ON l.id = d.learner_id WHERE l.user_id = :user ORDER BY d.study_date")
            .param("user", author.id())
            .query(LocalDate.class)
            .list());
  }

  @Test
  void aRunFromAClockAheadCountsNowAndOneTooOldIsRefused() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val id = create(author, "Clock", "q1").path("id").asString();
    clock.freeze();

    // When
    val ahead =
        http.assertJsonBody(
            run(
                author,
                id,
                "ahead",
                PracticeRunMode.QUIZ,
                List.of(),
                clock.instant().plus(Duration.ofDays(3))),
            200);
    val old =
        run(
            author,
            id,
            "old",
            PracticeRunMode.QUIZ,
            List.of(),
            clock.instant().minus(Duration.ofDays(8)));

    // Then
    assertEquals(
        clock.instant().toEpochMilli(),
        Instant.parse(ahead.path("practisedAt").asString()).toEpochMilli());
    assertEquals(400, old.statusCode(), old.body());
  }

  static Stream<Arguments> refusedSets() {
    return Stream.of(
        Arguments.of("title", content("t".repeat(121), "q")),
        Arguments.of("title", content("  ", "q")),
        Arguments.of("subject", with(content("t", "q"), "subject", "s".repeat(61))),
        Arguments.of("text", with(content("t", "q"), "text", "x".repeat(50_001))),
        Arguments.of("text", with(content("t", "q"), "text", " ")),
        Arguments.of("questions", content("t", "")),
        Arguments.of("questions", content("t", "x".repeat(200_001))));
  }

  @ParameterizedTest
  @MethodSource("refusedSets")
  void aSetOutsideItsLimitsIsRefused(final String field, final Map<String, Object> body)
      throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);

    // When
    val refused = api.post(author, SETS, body);

    // Then
    assertEquals(400, refused.statusCode(), refused.body());
    assertEquals(true, refused.body().contains("\"" + field + "\""), refused.body());
    assertEquals(0, read(author, SETS).path("items").size());
  }

  @Test
  void aSetAtItsLimitsIsSaved() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val body = content("t".repeat(120), "q");
    body.put("subject", "s".repeat(60));
    body.put("text", "x".repeat(50_000));

    // When & Then
    assertEquals(201, api.post(author, SETS, body).statusCode());
  }

  @Test
  void theListIsPagedAndSearchedMostRecentlyActiveFirst() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val first = create(author, "Alpha 100%", "q1").path("id").asString();
    create(author, "Beta", "q1");
    create(author, "Gamma", "q1");
    run(author, first, "bump", PracticeRunMode.QUIZ, List.of(), null);

    // When
    val page = read(author, SETS + "?first=2");
    val rest = read(author, SETS + "?first=2&after=" + page.path("nextCursor").asString());
    val found = read(author, SETS + "?q=100%25");

    // Then
    assertEquals(List.of("Alpha 100%", "Gamma"), field(page.path("items"), "title"));
    assertEquals(List.of("Beta"), field(rest.path("items"), "title"));
    assertEquals(false, rest.path("hasNext").asBoolean());
    assertEquals(List.of("Alpha 100%"), field(found.path("items"), "title"));
  }

  @Test
  void deletingASetDeletesItsRuns() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val gone = create(author, "Gone", "q1");
    val id = gone.path("id").asString();
    val kept = create(author, "Kept", "q1").path("id").asString();
    run(author, id, "a", PracticeRunMode.QUIZ, List.of(verdict(ids(gone).getFirst(), true)), null);
    run(author, kept, "b", PracticeRunMode.QUIZ, List.of(), null);

    val runs =
        jdbc.sql("SELECT id FROM self_study_run WHERE set_id = :set")
            .param("set", Long.parseLong(id))
            .query(Long.class)
            .list();

    // When
    val deleted = delete(author, SETS + "/" + id);

    // Then
    assertEquals(204, deleted.statusCode(), deleted.body());
    assertEquals(404, api.get(author, SETS + "/" + id).statusCode());
    assertEquals(0, count("self_study_set", "id", id));
    assertEquals(0, count("self_study_run", "set_id", id));
    assertEquals(1, count("self_study_run", "set_id", kept));
    assertEquals(
        0,
        jdbc.sql("SELECT count(*) FROM self_study_run_answer WHERE run_id IN (:runs)")
            .param("runs", runs)
            .query(Integer.class)
            .single());
  }

  private void deliver(final String setId) {
    val consumer = consumer();
    jdbc.sql(
            "SELECT payload::text FROM outbox_event WHERE event_type = :type"
                + " AND payload ->> 'practiceSetId' = :id ORDER BY id")
        .param("type", PracticeRunRecordedV1.EVENT_TYPE)
        .param("id", setId)
        .query(String.class)
        .list()
        .forEach(
            payload ->
                consumer.handle(
                    RequestContext.system(consumer.consumerName(), clock),
                    new InboundEvent<>(
                        null, json.readValue(payload, PracticeRunRecordedV1.class))));
  }

  @SuppressWarnings("unchecked")
  private EventHandler<PracticeRunRecordedV1> consumer() {
    return (EventHandler<PracticeRunRecordedV1>)
        handlers.stream()
            .filter(handler -> handler.eventType().equals(PracticeRunRecordedV1.EVENT_TYPE))
            .findFirst()
            .orElseThrow();
  }

  private int count(final String table, final String column, final String id) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE " + column + " = :id")
        .param("id", Long.parseLong(id))
        .query(Integer.class)
        .single();
  }

  private static Instant at(
      final LocalDate day, final int hour, final int minute, final ZoneId zone) {
    return LocalDateTime.of(day, LocalTime.of(hour, minute)).atZone(zone).toInstant();
  }

  private static Map<String, Object> content(final String title, final String... questions) {
    val body = new HashMap<String, Object>();
    body.put("title", title);
    body.put("subject", "Geography");
    body.put("text", "1. " + String.join("\n", questions));
    body.put(
        "questions", Stream.of(questions).map(question -> Map.of("content", question)).toList());
    return body;
  }

  private static Map<String, Object> with(
      final Map<String, Object> body, final String field, final Object value) {
    body.put(field, value);
    return body;
  }

  /** The learner's own verdict, which counts for a question without a key. */
  private static Map<String, Object> verdict(final String questionId, final boolean known) {
    return Map.of("questionId", questionId, "isKnown", known);
  }

  private JsonNode create(final Person author, final String title, final String... questions)
      throws Exception {
    return http.assertJsonBody(api.post(author, SETS, content(title, questions)), 201);
  }

  private JsonNode read(final Person person, final String path) throws Exception {
    return http.assertJsonBody(api.get(person, path), 200);
  }

  private HttpResponse<String> delete(final Person person, final String path) throws Exception {
    return http.request(port, "DELETE", path, person.token(), null);
  }

  private HttpResponse<String> run(
      final Person person,
      final String setId,
      final String clientRunId,
      final PracticeRunMode mode,
      final List<Map<String, Object>> answers,
      final Instant practisedAt)
      throws Exception {
    val body = new HashMap<String, Object>();
    body.put("clientRunId", clientRunId);
    body.put("mode", mode.name());
    body.put("answers", answers);
    body.put("practisedAt", practisedAt == null ? null : practisedAt.toString());
    return api.post(person, SETS + "/" + setId + "/runs", body);
  }

  private int status(
      final Person person,
      final String setId,
      final String clientRunId,
      final List<Map<String, Object>> answers) {
    try {
      return run(person, setId, clientRunId, PracticeRunMode.RACE, answers, null).statusCode();
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private static List<String> ids(final JsonNode set) {
    return field(set.path("questions"), "id");
  }

  private static List<String> field(final JsonNode array, final String name) {
    return array.valueStream().map(item -> item.path(name).asString()).toList();
  }
}
