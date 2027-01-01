package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.LEARNER_ROLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.event.PracticeRunRecordedV1;
import io.trellis.assessment.application.selfstudy.usecase.examining.SettleDueMockExamsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.events.consumer.EventHandler;
import io.trellis.platform.events.consumer.InboundEvent;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Mock exams over a student's own set, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class MockExamApiTest {
  private static final String SETS = "/api/me/practice-sets";
  private static final String ZONE = "Asia/Ho_Chi_Minh";

  // Single choice, statements, fill in the blank and essay, as the browser writes them.
  private static final String SINGLE = "[\"Capital?\",[[\"Hanoi\",true],[\"Hue\",false]],null]";
  private static final String STATEMENTS = "[\"Which hold?\",[[\"a\",true],[\"b\",false]],null]";
  private static final String BLANK = "[\"2+2=\",[],\"Four\"]";
  private static final String ESSAY = "[\"Explain.\",[],null]";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final SettleDueMockExamsUseCase settleDueMockExams;
  private final List<EventHandler<?>> handlers;
  private final JsonMapper json;
  private AssessmentApi api;

  @BeforeEach
  void createDriver() {
    api = new AssessmentApi(http, identities, port);
    clock.freeze();
  }

  @Test
  void onlyTheSetsOwnerReachesItsExams() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val other = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val examId = start(author, setId, "a", null).path("id").asString();
    val path = exams(setId) + "/" + examId;
    val otherSet = fourKinds(other);

    // When & Then
    assertEquals(404, api.get(other, exams(setId)).statusCode());
    assertEquals(404, api.get(other, path).statusCode());
    assertEquals(404, api.post(other, exams(setId), settings("b", null)).statusCode());
    assertEquals(404, save(other, setId, examId, List.of()).statusCode());
    assertEquals(404, submit(other, setId, examId, List.of()).statusCode());
    // The exam is not reachable through a set of the caller's own either.
    assertEquals(404, api.get(other, exams(otherSet) + "/" + examId).statusCode());
  }

  @Test
  void theServerMarksTheAnswersAndKeepsTheKeyFromAnOpenExam() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val started = start(author, setId, "a", null);
    val ids = questionIds(started);

    // When: right choice, one of two statements right, the blank in another case, an essay
    val done =
        http.assertJsonBody(
            submit(
                author,
                setId,
                started.path("id").asString(),
                List.of(
                    chosen(ids.get(0), "1"),
                    Map.of(
                        "questionId",
                        ids.get(1),
                        "statements",
                        List.of(
                            Map.of("choiceId", "1", "value", true),
                            Map.of("choiceId", "2", "value", true))),
                    typed(ids.get(2), "  FOUR "),
                    typed(ids.get(3), "Because."))),
            200);

    // Then
    val question = started.path("questions").get(0);
    assertTrue(question.path("mark").isNull() || question.path("mark").isMissingNode());
    assertTrue(question.path("choices").get(0).path("correct").isNull());
    assertEquals(
        List.of("CORRECT", "PARTIAL", "CORRECT", "SELF_CHECK"), field(done, "questions", "mark"));
    // (1 + 1/2 + 1) of three marked questions, out of ten.
    assertEquals("8.33", done.path("score").decimalValue().toPlainString());
    assertEquals(2, done.path("rightCount").asInt());
    assertEquals(3, done.path("markedCount").asInt());
    val progress = read(author, SETS + "/" + setId + "/progress");
    assertEquals(List.of("KNOWN", "MISSED", "KNOWN", "NEW"), field(progress, "questions", "state"));
    assertTrue(progress.path("best").isNull());
    // Only the statements were missed; the essay has no item at all.
    assertEquals(List.of(ids.get(1)), mistakes(setId));
    assertEquals(3, count("mistake_item", setId));
  }

  @Test
  void aStartSentTwiceMakesOneExamAndAHandInSentTwiceKeepsTheFirstMark() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);

    // When
    val first = start(author, setId, "once", 10);
    val again = start(author, setId, "once", 10);
    val reused = api.post(author, exams(setId), settings("once", 20));
    val ids = questionIds(first);
    val id = first.path("id").asString();
    val done =
        http.assertJsonBody(submit(author, setId, id, List.of(chosen(ids.get(0), "1"))), 200);
    val resent = http.assertJsonBody(submit(author, setId, id, List.of()), 200);

    // Then
    assertEquals(id, again.path("id").asString());
    assertEquals(409, reused.statusCode(), reused.body());
    assertEquals(done.path("score"), resent.path("score"));
    assertEquals(409, save(author, setId, id, List.of()).statusCode());
    assertEquals(1, count("self_study_mock", setId));
    assertEquals(1, count("self_study_run", setId));
  }

  @Test
  void anAnswerToAQuestionOrChoiceOutsideTheExamIsRefused() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val started = start(author, setId, "a", null);
    val id = started.path("id").asString();
    val first = questionIds(started).getFirst();

    // When & Then
    assertEquals(400, save(author, setId, id, List.of(chosen("999", "1"))).statusCode());
    assertEquals(400, save(author, setId, id, List.of(chosen(first, "9"))).statusCode());
    assertEquals(400, submit(author, setId, id, List.of(chosen("999", "1"))).statusCode());
    assertTrue(read(author, exams(setId) + "/" + id).path("submittedAt").isNull());
  }

  @Test
  void whenTimeRunsOutOnlyWhatWasSavedInTimeCounts() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val late = start(author, setId, "late", 1);
    val ids = questionIds(late);
    val lateId = late.path("id").asString();
    val unread = start(author, setId, "unread", 1).path("id").asString();
    http.assertJsonBody(save(author, setId, lateId, List.of(chosen(ids.get(0), "1"))), 200);

    // When
    clock.set(clock.instant().plus(Duration.ofMinutes(2)));
    val refused = save(author, setId, lateId, List.of(typed(ids.get(2), "four")));
    val done =
        http.assertJsonBody(submit(author, setId, lateId, List.of(typed(ids.get(2), "four"))), 200);
    val listed = read(author, exams(setId));

    // Then
    assertEquals(409, refused.statusCode(), refused.body());
    assertEquals(1, done.path("rightCount").asInt());
    assertEquals(late.path("deadlineAt"), done.path("submittedAt"));
    // The one nobody handed in is closed at its deadline by the first read.
    for (val item : listed.path("items")) {
      assertTrue(!item.path("submittedAt").isNull(), listed.toString());
    }
    assertEquals(
        0, read(author, exams(setId) + "/" + unread).path("score").decimalValue().signum());
  }

  @Test
  void theClockHandsInADueExamOnTheDayOfItsDeadline() throws Exception {
    // Given
    val zone = ZoneId.of(ZONE);
    val day = LocalDate.now(zone).minusDays(2);
    clock.set(day.atTime(12, 0).atZone(zone).toInstant());
    val author = api.person(LEARNER_ROLE);
    http.assertJsonBody(
        http.request(
            port, "PUT", "/api/video-study/me/settings", author.token(), Map.of("timeZone", ZONE)),
        200);
    val setId = fourKinds(author);
    val deadline = start(author, setId, "a", 1).path("deadlineAt").asString();

    // When: two days later, with nobody reading it
    clock.set(clock.instant().plus(Duration.ofDays(2)));
    tick();
    tick();
    deliver(setId);

    // Then
    assertEquals(
        Instant.parse(deadline),
        jdbc.sql("SELECT submitted_at FROM self_study_mock WHERE set_id = :id")
            .param("id", Long.parseLong(setId))
            .query(OffsetDateTime.class)
            .single()
            .toInstant());
    assertEquals(1, count("self_study_run", setId));
    assertEquals(List.of(day), studyDays(author));
  }

  @Test
  void theClockLeavesAnExamThatIsNotDue() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    start(author, setId, "untimed", null);
    start(author, setId, "long", 10);
    start(author, setId, "grace", 1);

    // When: the shortest is past its deadline but still within the grace
    clock.set(clock.instant().plus(Duration.ofSeconds(63)));
    tick();

    // Then
    assertEquals(3, open(setId));
    assertEquals(0, count("self_study_run", setId));
  }

  @Test
  void theClockAndTheLearnerHandInADueExamOnce() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val sent = new HashMap<String, String>();
    for (int index = 0; index < 5; index++) {
      val setId = fourKinds(author);
      sent.put(setId, start(author, setId, "race" + index, 1).path("id").asString());
    }
    clock.set(clock.instant().plus(Duration.ofMinutes(2)));

    // When
    try (val pool = Executors.newVirtualThreadPerTaskExecutor()) {
      val job = CompletableFuture.runAsync(this::tick, pool);
      val hands =
          sent.entrySet().stream()
              .map(
                  exam ->
                      CompletableFuture.supplyAsync(
                          () -> handInStatus(author, exam.getKey(), exam.getValue()), pool))
              .toList();
      job.join();
      hands.forEach(hand -> assertEquals(200, hand.join()));
    }

    // Then
    for (val setId : sent.keySet()) {
      assertEquals(0, open(setId));
      assertEquals(1, count("self_study_run", setId));
      assertEquals(1, announced(setId).size());
    }
  }

  @Test
  void anEssayOnlyExamCountsForTheStreakAndAddsNoMistake() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId =
        http.assertJsonBody(api.post(author, SETS, content(ESSAY)), 201).path("id").asString();
    val started = start(author, setId, "a", null);

    // When
    http.assertJsonBody(
        submit(
            author,
            setId,
            started.path("id").asString(),
            List.of(typed(questionIds(started).getFirst(), "Because."))),
        200);
    deliver(setId);

    // Then
    assertEquals(1, count("self_study_run", setId));
    assertEquals(1, studyDays(author).size());
    assertFalse(read(author, SETS + "/" + setId).path("lastPractisedAt").isNull());
    assertEquals(0, count("mistake_item", setId));
  }

  @Test
  void theHistoryIsPagedNewestFirst() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val first = start(author, setId, "1", null).path("id").asString();
    val second = start(author, setId, "2", null).path("id").asString();
    val third = start(author, setId, "3", null).path("id").asString();

    // When: the three started in the same instant
    val page = read(author, exams(setId) + "?size=2");
    val rest = read(author, exams(setId) + "?size=2&page=1");

    // Then
    assertEquals(3, page.path("total").asInt());
    assertEquals(List.of(third, second), field(page, "items", "id"));
    assertEquals(List.of(first), field(rest, "items", "id"));
  }

  @Test
  void onlyWrongAndRetryAskWhatWasMissed() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val none = settings("none", null);
    none.put("onlyWrong", true);
    val nothing = api.post(author, exams(setId), none);
    val started = start(author, setId, "a", null);
    val ids = questionIds(started);
    val id = started.path("id").asString();
    http.assertJsonBody(submit(author, setId, id, List.of(chosen(ids.get(0), "1"))), 200);

    // When
    val wrong = settings("wrong", null);
    wrong.put("onlyWrong", true);
    val retry = settings("retry", null);
    retry.put("retryOf", id);

    // Then
    assertEquals(422, nothing.statusCode(), nothing.body());
    val expected = List.of(ids.get(1), ids.get(2));
    assertEquals(
        expected, questionIds(http.assertJsonBody(api.post(author, exams(setId), wrong), 200)));
    assertEquals(
        expected, questionIds(http.assertJsonBody(api.post(author, exams(setId), retry), 200)));
  }

  @Test
  void anExamKeepsItsQuestionsWhenTheSetChangesAndGoesWithTheSet() throws Exception {
    // Given
    val author = api.person(LEARNER_ROLE);
    val setId = fourKinds(author);
    val id = start(author, setId, "a", null).path("id").asString();
    http.assertJsonBody(
        api.put(author, SETS + "/" + setId, 1, content("[\"New?\",[],\"x\"]")), 200);

    // When
    val kept = read(author, exams(setId) + "/" + id);
    val done = http.assertJsonBody(submit(author, setId, id, List.of()), 200);
    val deleted = http.request(port, "DELETE", SETS + "/" + setId, author.token(), null);

    // Then
    assertEquals(4, kept.path("questions").size());
    assertEquals(3, done.path("markedCount").asInt());
    assertEquals(204, deleted.statusCode(), deleted.body());
    assertEquals(0, count("self_study_mock", setId));
  }

  private void tick() {
    settleDueMockExams.execute(RequestContext.system("test", clock));
  }

  private int handInStatus(final Person person, final String setId, final String examId) {
    try {
      return submit(person, setId, examId, List.of()).statusCode();
    } catch (final Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private List<String> announced(final String setId) {
    return jdbc.sql(
            "SELECT payload::text FROM outbox_event WHERE event_type = :type"
                + " AND payload ->> 'practiceSetId' = :id ORDER BY id")
        .param("type", PracticeRunRecordedV1.EVENT_TYPE)
        .param("id", setId)
        .query(String.class)
        .list();
  }

  // The shared context keeps the relay off, so the announced events go to the consumer by hand.
  @SuppressWarnings("unchecked")
  private void deliver(final String setId) {
    val consumer =
        (EventHandler<PracticeRunRecordedV1>)
            handlers.stream()
                .filter(handler -> handler.eventType().equals(PracticeRunRecordedV1.EVENT_TYPE))
                .findFirst()
                .orElseThrow();
    announced(setId)
        .forEach(
            payload ->
                consumer.handle(
                    RequestContext.system(consumer.consumerName(), clock),
                    new InboundEvent<>(
                        null, json.readValue(payload, PracticeRunRecordedV1.class))));
  }

  private List<LocalDate> studyDays(final Person person) {
    return jdbc.sql(
            "SELECT d.study_date FROM practice_study_day d JOIN video_learner l"
                + " ON l.id = d.learner_id WHERE l.user_id = :user ORDER BY d.study_date")
        .param("user", person.id())
        .query(LocalDate.class)
        .list();
  }

  private List<String> mistakes(final String setId) {
    return jdbc.sql(
            "SELECT i.question_id FROM mistake_item i WHERE i.set_id = :id AND EXISTS"
                + " (SELECT 1 FROM mistake_event e WHERE e.item_id = i.id AND NOT e.correct)"
                + " ORDER BY i.id")
        .param("id", Long.parseLong(setId))
        .query(String.class)
        .list();
  }

  private int open(final String setId) {
    return jdbc.sql(
            "SELECT count(*) FROM self_study_mock WHERE set_id = :id AND submitted_at IS NULL")
        .param("id", Long.parseLong(setId))
        .query(Integer.class)
        .single();
  }

  private static String exams(final String setId) {
    return SETS + "/" + setId + "/mock-exams";
  }

  private String fourKinds(final Person author) throws Exception {
    return http.assertJsonBody(
            api.post(author, SETS, content(SINGLE, STATEMENTS, BLANK, ESSAY)), 201)
        .path("id")
        .asString();
  }

  private static Map<String, Object> content(final String... questions) {
    val kinds =
        Map.of(SINGLE, "SINGLE", STATEMENTS, "STATEMENTS", BLANK, "FILL_BLANK", ESSAY, "ESSAY");
    val body = new HashMap<String, Object>();
    body.put("title", "Mock");
    body.put("text", "1. text");
    body.put(
        "questions",
        Stream.of(questions)
            .map(
                question ->
                    Map.of("content", question, "kind", kinds.getOrDefault(question, "FILL_BLANK")))
            .toList());
    return body;
  }

  private static Map<String, Object> settings(final String clientId, final Integer minutes) {
    val body = new HashMap<String, Object>();
    body.put("clientAttemptId", clientId);
    body.put("timeLimitMinutes", minutes);
    return body;
  }

  private JsonNode start(
      final Person person, final String setId, final String clientId, final Integer minutes)
      throws Exception {
    return http.assertJsonBody(api.post(person, exams(setId), settings(clientId, minutes)), 200);
  }

  private HttpResponse<String> save(
      final Person person,
      final String setId,
      final String examId,
      final List<Map<String, Object>> answers)
      throws Exception {
    return http.request(
        port,
        "PUT",
        exams(setId) + "/" + examId + "/answers",
        person.token(),
        Map.of("answers", answers));
  }

  private HttpResponse<String> submit(
      final Person person,
      final String setId,
      final String examId,
      final List<Map<String, Object>> answers)
      throws Exception {
    return api.post(person, exams(setId) + "/" + examId + "/submit", Map.of("answers", answers));
  }

  private static Map<String, Object> chosen(final String questionId, final String choiceId) {
    return Map.of("questionId", questionId, "choiceIds", List.of(choiceId));
  }

  private static Map<String, Object> typed(final String questionId, final String text) {
    return Map.of("questionId", questionId, "text", text);
  }

  private JsonNode read(final Person person, final String path) throws Exception {
    return http.assertJsonBody(api.get(person, path), 200);
  }

  private static List<String> questionIds(final JsonNode exam) {
    return field(exam, "questions", "id");
  }

  private static List<String> field(final JsonNode node, final String list, final String name) {
    return node.path(list).valueStream().map(item -> item.path(name).asString()).toList();
  }

  private int count(final String table, final String setId) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE set_id = :id")
        .param("id", Long.parseLong(setId))
        .query(Integer.class)
        .single();
  }
}
