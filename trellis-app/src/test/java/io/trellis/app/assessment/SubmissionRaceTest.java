package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.AttemptApi.questionId;
import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.attempt.usecase.SettleDueAttemptsUseCase;
import io.trellis.assessment.application.grading.usecase.ScoreOlderAttemptsUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.events.consumer.EventDispatcher;
import io.trellis.platform.events.consumer.EventHandler;
import io.trellis.platform.events.consumer.IncomingMessage;
import io.trellis.platform.events.envelope.EventEnvelope;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A paper meeting everything else that can end or change it at the same moment, over real HTTP,
 * threads and transactions. Whatever wins, a paper is handed in once, graded once and announced
 * once, and keeps exactly the answers that were accepted.
 */
@SecurityTestContext
@RequiredArgsConstructor
class SubmissionRaceTest {
  private static final int CLASS_SIZE = 12;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final SettleDueAttemptsUseCase settleDueAttempts;
  private final ScoreOlderAttemptsUseCase scoreOlderAttempts;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final PlatformTransactionManager transactions;
  private final EventDispatcher dispatcher;
  private final List<EventHandler<?>> handlers;
  private final JsonMapper json;
  private final MeterRegistry meters;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private String classId;
  private String examId;

  private record Sitting(Person student, JsonNode paper) {
    long id() {
      return Long.parseLong(paper.path("id").asString());
    }
  }

  @BeforeEach
  void aTeacherWithAClassAndAnExamOfEveryType() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    classId = api.createClass(teacher, "Race class");
    examId = attempts.createFullExam(teacher);
    // A round needs somebody to get it before anyone sits it.
    join(api.student());
  }

  @RepeatedTest(3)
  void aClassHandingInWhileTheTeacherClosesGetsOnePaperAndOneGradeEach() throws Exception {
    // Given
    val round = assign(settings("Bell", classId));
    val sittings = sittings(round, CLASS_SIZE);
    val calls = handIns(sittings);
    calls.add(command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)));

    // When
    val responses = race(calls);

    // Then
    api.json(responses.getLast(), 200);
    for (int i = 0; i < sittings.size(); i++) {
      val receipt = api.json(responses.get(i), 200);
      val byStudent = receipt.path("kind").asString().equals("STUDENT");
      assertTrue(byStudent || receipt.path("kind").asString().equals("TEACHER_CLOSED"));
      assertHandedInOnce(sittings.get(i), receipt);
      assertEquals(byStudent ? 8 : 0, receipt.path("answeredCount").asInt());
      assertEquals(byStudent ? "7.00" : "0.00", score(sittings.get(i)).toPlainString());
    }
  }

  @RepeatedTest(3)
  void aPaperReleasedAtHandInWhileTheRoundClosesIsReleasedOnce() throws Exception {
    // Given an exam a machine marks whole, so handing in also releases
    val round = assignReleasing("Released at once");
    val sittings = sittings(round, CLASS_SIZE);
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (val sitting : sittings) {
      val answers = List.of(to(sitting.paper(), "one", Map.of("optionIds", List.of("A"))));
      calls.add(() -> attempts.handIn(sitting.student(), sitting.paper(), answers));
    }
    calls.add(command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)));

    // When
    val responses = race(calls);

    // Then
    api.json(responses.getLast(), 200);
    for (int i = 0; i < sittings.size(); i++) {
      api.json(responses.get(i), 200);
      assertEquals(1, count("exam_grade", sittings.get(i)));
      assertEquals(1, count("exam_release", sittings.get(i)));
    }
  }

  @RepeatedTest(3)
  void aLeaveLimitReachedWhileTheRoundClosesHandsInOnce() throws Exception {
    // Given
    val round = assign(with(settings("Leaving", classId), "leaveLimit", 1));
    val sittings = sittings(round, CLASS_SIZE);
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (val sitting : sittings) {
      val leave =
          Map.of(
              "clientEventId",
              UUID.randomUUID().toString(),
              "kind",
              "LEFT",
              "leftAt",
              clock.instant().toString());
      calls.add(() -> attempts.leave(sitting.student(), sitting.paper(), leave));
    }
    calls.add(command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)));

    // When
    val responses = race(calls);

    // Then
    api.json(responses.getLast(), 200);
    for (int i = 0; i < sittings.size(); i++) {
      assertEquals("HANDED_IN", api.json(responses.get(i), 200).path("state").asString());
      assertHandedInOnce(sittings.get(i), null);
    }
  }

  @RepeatedTest(3)
  void cancellingWhileBarredStudentsStillTryToWriteEndsTheirPapersOnce() throws Exception {
    // Given papers that only the cancelling can end
    val round = assign(settings("Called off", classId));
    val sittings = sittings(round, 4);
    api.json(
        api.post(
            teacher,
            path(round) + "/participants/restrict",
            Map.of(
                "studentIds",
                sittings.stream().map(sitting -> sitting.student().id().toString()).toList(),
                "reason",
                "Stop")),
        200);
    val calls = handIns(sittings);
    calls.add(command(round, "cancel", Map.of("reason", "Called off")));

    // When
    val responses = race(calls);

    // Then
    api.json(responses.getLast(), 200);
    for (int i = 0; i < sittings.size(); i++) {
      val response = responses.get(i);
      // Before the cancel the student is barred; after it the round is no longer theirs to see, or
      // the paper answers with its receipt.
      assertTrue(List.of(200, 404, 409).contains(response.statusCode()), response.body());
      assertHandedInOnce(sittings.get(i), null);
      assertEquals(0, count("exam_attempt_answer", sittings.get(i)));
    }
  }

  @RepeatedTest(3)
  void theClockJobAndLateHandInsGiveOnePaperAtItsDeadline() throws Exception {
    // Given papers whose time and grace have passed
    val round = assign(settings("Too late", classId));
    val sittings = sittings(round, CLASS_SIZE);
    clock.advance(Duration.ofMinutes(31));
    val calls = handIns(sittings);
    calls.add(this::runClockJob);

    // When
    val responses = race(calls);

    // Then
    for (int i = 0; i < sittings.size(); i++) {
      val receipt = api.json(responses.get(i), 200);
      assertEquals("CLOCK", receipt.path("kind").asString());
      assertEquals(
          sittings.get(i).paper().path("deadlineAt").asString(),
          receipt.path("handedInAt").asString());
      assertEquals(0, receipt.path("answeredCount").asInt());
      assertHandedInOnce(sittings.get(i), receipt);
    }
  }

  @RepeatedTest(5)
  void everyAutosaveAcceptedBeforeTheReceiptIsKeptAndNoneAfterIt() throws Exception {
    // Given
    val sitting = sittings(assign(settings("Last second", classId)), 1).getFirst();
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (val answer : rightAnswers(sitting.paper())) {
      calls.add(() -> attempts.save(sitting.student(), sitting.paper(), answer));
    }
    calls.add(() -> attempts.handIn(sitting.student(), sitting.paper(), null));

    // When
    val responses = race(calls);

    // Then
    val receipt = api.json(responses.getLast(), 200);
    int accepted = 0;
    for (val response : responses.subList(0, responses.size() - 1)) {
      if (response.statusCode() == 200) {
        assertTrue(!api.json(response, 200).path("items").path(0).path("stale").asBoolean());
        accepted++;
      } else {
        assertEquals("ATTEMPT_OVER", api.json(response, 409).path("code").asString());
      }
    }
    assertEquals(accepted, receipt.path("answeredCount").asInt());
    assertEquals(accepted, count("exam_attempt_answer", sitting));
    assertEquals(new BigDecimal(accepted + ".00"), score(sitting));
  }

  @Test
  void twoTabsSavingOneAnswerAtOnceKeepOneAndTellTheOther() throws Exception {
    // Given
    val sitting = sittings(assign(settings("Two tabs", classId)), 1).getFirst();
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 10; i++) {
      val answer = to(sitting.paper(), "essay", Map.of("text", "tab " + i));
      calls.add(() -> attempts.save(sitting.student(), sitting.paper(), answer));
    }

    // When
    val results =
        race(calls).stream()
            .map(response -> api.json(response, 200).path("items").path(0))
            .toList();

    // Then
    val kept = results.stream().filter(result -> !result.path("stale").asBoolean()).toList();
    assertEquals(1, kept.size(), results.toString());
    results.forEach(
        result -> assertEquals(kept.getFirst().path("response"), result.path("response")));
  }

  @Test
  void twoDevicesStartingAtOnceShareOneAttemptThatOnlyOneOfThemWrites() throws Exception {
    // Given
    val student = join(api.student());
    val round = assign(settings("Two devices", classId));
    val start = AttemptApi.MINE + "/" + round.path("id").asString() + "/attempts";
    val devices = List.of(newDevice(), newDevice());

    // When
    val starts =
        race(
            devices.stream()
                .<Callable<HttpResponse<String>>>map(
                    device -> () -> onDevice(student, "POST", start, device, null))
                .toList());

    // Then
    val winner = starts.getFirst().statusCode() == 200 ? 0 : 1;
    val id = api.json(starts.get(winner), 200).path("id").asString();
    assertEquals(
        "EXAM_ATTEMPT_DEVICE_MISMATCH",
        api.json(starts.get(1 - winner), 409).path("code").asString());
    assertEquals(1, attemptsOf(student, round));

    // When both hand in at once, only the device that holds the paper does
    val target = AttemptApi.ATTEMPTS + "/" + id + "/hand-in";
    val handIns =
        race(
            devices.stream()
                .<Callable<HttpResponse<String>>>map(
                    device -> () -> onDevice(student, "POST", target, device, null))
                .toList());

    // Then the other is refused, or is answered with the same receipt once the paper is in
    val receipt = api.json(handIns.get(winner), 200);
    if (handIns.get(1 - winner).statusCode() == 200) {
      assertEquals(receipt, api.json(handIns.get(1 - winner), 200));
    } else {
      assertEquals(
          "EXAM_ATTEMPT_DEVICE_MISMATCH",
          api.json(handIns.get(1 - winner), 409).path("code").asString());
    }
    assertEquals(1, count("SELECT count(*) FROM exam_grade WHERE attempt_id = ?", id));
  }

  @RepeatedTest(3)
  void startsRacingTheHandInNeverPassTheLastAllowedAttempt() throws Exception {
    // Given one of two attempts used
    val round = assign(with(settings("Last go", classId), "maxAttempts", 2));
    val first = sittings(round, 1).getFirst();
    val student = first.student();
    api.json(attempts.handIn(student, first.paper(), null), 200);
    val starts = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 10; i++) {
      starts.add(() -> attempts.start(student, round));
    }

    // When
    val ids =
        race(starts).stream()
            .map(response -> api.json(response, 200).path("id").asString())
            .distinct()
            .toList();

    // Then
    assertEquals(1, ids.size(), ids.toString());
    assertEquals(2, attemptsOf(student, round));

    // When the last one is handed in while more starts arrive
    val last = api.json(api.get(student, AttemptApi.ATTEMPTS + "/" + ids.getFirst()), 200);
    starts.add(() -> attempts.handIn(student, last, null));
    val responses = race(starts);

    // Then each start finds the running paper or is told there is none left
    api.json(responses.getLast(), 200);
    for (val response : responses.subList(0, responses.size() - 1)) {
      if (response.statusCode() == 200) {
        assertEquals(ids.getFirst(), api.json(response, 200).path("id").asString());
      } else {
        assertEquals("ATTEMPT_LIMIT_REACHED", api.json(response, 409).path("code").asString());
      }
    }
    assertEquals(2, attemptsOf(student, round));
  }

  @Test
  void aDatabaseFailureWhileGradingOrReleasingUndoesTheWholeHandIn() throws Exception {
    for (val table : List.of("exam_grade", "exam_release")) {
      // Given
      val sitting = sittings(assignReleasing("Broken " + table), 1).getFirst();
      val answers = List.of(to(sitting.paper(), "one", Map.of("optionIds", List.of("A"))));

      // When
      val failed =
          refusing(
              table, sitting, () -> attempts.handIn(sitting.student(), sitting.paper(), answers));

      // Then
      assertTrue(failed.statusCode() >= 500, failed.body());
      assertEquals("RUNNING", state(sitting));
      assertEquals(0, count("exam_grade", sitting));
      assertEquals(0, count("exam_release", sitting));
      assertEquals(0, count("exam_attempt_answer", sitting));
      api.json(attempts.handIn(sitting.student(), sitting.paper(), answers), 200);
      assertEquals(1, count("exam_grade", sitting));
      assertEquals(1, count("exam_release", sitting));
      assertEquals(1, count("exam_attempt_answer", sitting));
    }
  }

  @Test
  void aPaperThatCannotBeHandedInDoesNotHoldBackTheCloseOrTheOthers() throws Exception {
    // Given
    val round = assign(settings("One bad paper", classId));
    val sittings = sittings(round, 3);
    val bad = sittings.getFirst();
    val failures = failedHandIns();

    // When
    val closed =
        refusing(
            "exam_grade",
            bad,
            command(round, "close", Map.of("reason", "Bell", "confirmRunning", true)));

    // Then the round is closed, the others are in and the bad paper still shows as being taken
    assertEquals("CLOSED", api.json(closed, 200).path("state").asString());
    assertEquals(1, api.json(closed, 200).path("takingCount").asInt());
    sittings.subList(1, 3).forEach(sitting -> assertHandedInOnce(sitting, null));
    assertEquals("RUNNING", state(bad));
    assertEquals(0, count("exam_grade", bad));
    assertEquals(0, notices(bad));
    assertEquals(failures + 1, failedHandIns());

    // And nothing more is written into it
    val save =
        refusing(
            "exam_grade",
            bad,
            () -> attempts.save(bad.student(), bad.paper(), rightAnswers(bad.paper())[0]));
    assertTrue(save.statusCode() >= 500, save.body());
    assertEquals(0, count("exam_attempt_answer", bad));

    // When the clock job can hand it in
    runClockJob();

    // Then it goes in as the teacher closed it
    assertHandedInOnce(bad, null);
    assertEquals(
        "TEACHER_CLOSED",
        api.json(attempts.handIn(bad.student(), bad.paper(), null), 200).path("kind").asString());
  }

  @Test
  void aPaperTheClockJobCannotHandInDoesNotHoldBackTheOthers() throws Exception {
    // Given the failing paper ahead of the others
    val sittings = sittings(assign(settings("Bad first", classId)), 3);
    val bad = sittings.getFirst();
    clock.advance(Duration.ofMinutes(31));
    val failures = failedHandIns();

    // When
    refusing("exam_grade", bad, this::runClockJob);
    refusing("exam_grade", bad, this::runClockJob);

    // Then each run tries it once more and the others went in the first time
    assertEquals("RUNNING", state(bad));
    assertEquals(0, notices(bad));
    sittings.subList(1, 3).forEach(sitting -> assertHandedInOnce(sitting, null));
    assertEquals(failures + 2, failedHandIns());
    runClockJob();
    assertHandedInOnce(bad, null);
  }

  private double failedHandIns() {
    return meters.get("assessment.attempt.hand-in.failed").counter().count();
  }

  @Test
  void theTeachersScoreStaysWhateverIsSentOrRunAgain() throws Exception {
    // Given
    val sitting = sittings(assign(settings("Marked", classId)), 1).getFirst();
    val answers = List.of(to(sitting.paper(), "essay", Map.of("text", "Because")));
    val receipt = api.json(attempts.handIn(sitting.student(), sitting.paper(), answers), 200);
    val scores =
        Map.of(
            "gradeNumber",
            1,
            "items",
            List.of(
                Map.of("questionRevisionId", questionId(sitting.paper(), "essay"), "points", 1)));
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 10; i++) {
      calls.add(() -> attempts.handIn(sitting.student(), sitting.paper(), answers));
    }
    calls.add(
        () -> {
          scoreOlderAttempts.execute(RequestContext.system("test", clock));
          return runClockJob();
        });
    calls.add(() -> api.post(teacher, "/api/exam-attempts/" + sitting.id() + "/grades", scores));

    // When
    val responses = race(calls);

    // Then
    api.json(responses.getLast(), 200);
    responses.subList(0, 10).forEach(response -> assertEquals(receipt, api.json(response, 200)));
    assertEquals(
        List.of(new BigDecimal("0.00"), new BigDecimal("1.00")),
        jdbc.sql("SELECT score FROM exam_grade WHERE attempt_id = ? ORDER BY number")
            .param(sitting.id())
            .query(BigDecimal.class)
            .list());
    assertEquals(1, notices(sitting));
  }

  /**
   * A teacher's command holds the round and then waits for its papers, so a request that holds a
   * paper must never wait for the round: the two would deadlock.
   */
  @Test
  void writingAPaperNeverWaitsForTheLockOfItsRound() throws Exception {
    // Given
    val round = assign(with(settings("Locked", classId), "leaveLimit", 1));
    val leaving = sittings(round, 1).getFirst();
    val writing = sittings(round, 1).getFirst();
    val released = sittings(assignReleasing("Locked and released"), 1).getFirst();
    val leave =
        Map.of(
            "clientEventId",
            UUID.randomUUID().toString(),
            "kind",
            "LEFT",
            "leftAt",
            clock.instant().toString());
    final List<Callable<HttpResponse<String>>> writes =
        List.of(
            () -> attempts.leave(leaving.student(), leaving.paper(), leave),
            () ->
                attempts.save(writing.student(), writing.paper(), rightAnswers(writing.paper())[0]),
            () -> attempts.handIn(writing.student(), writing.paper(), null),
            () ->
                attempts.handIn(
                    released.student(),
                    released.paper(),
                    List.of(to(released.paper(), "one", Map.of("optionIds", List.of("A"))))));

    // When every round involved is held as closing one holds it. The pool is closed only after the
    // lock is gone, so a request that does wait fails the test instead of hanging it.
    try (val pool = Executors.newSingleThreadExecutor()) {
      new TransactionTemplate(transactions)
          .executeWithoutResult(
              held -> {
                jdbc.sql("SELECT id FROM exam_round WHERE owner_id = ? FOR UPDATE")
                    .param(teacher.id())
                    .query(Long.class)
                    .list();
                for (val write : writes) {
                  // Then each request ends while the lock is still held
                  try {
                    api.json(pool.submit(write).get(10, TimeUnit.SECONDS), 200);
                  } catch (InterruptedException | ExecutionException | TimeoutException blocked) {
                    throw new AssertionError("A paper request waited for its round", blocked);
                  }
                }
              });
    }
  }

  /** The shared context keeps the relay off, so what it would send is delivered by hand. */
  @Test
  void aNoticeDeliveredAgainOrOutOfOrderAddsNothing() throws Exception {
    // Given a hand-in, marked, released, marked again and released again
    val sitting = sittings(assign(settings("Replayed", classId)), 1).getFirst();
    val essay = questionId(sitting.paper(), "essay");
    api.json(
        attempts.handIn(
            sitting.student(),
            sitting.paper(),
            List.of(to(sitting.paper(), "essay", Map.of("text", "Because")))),
        200);
    val handedIn = notices(sitting.id(), 0).getFirst();
    race(List.of(() -> deliver(handedIn), () -> deliver(handedIn), () -> deliver(handedIn)));
    assertEquals(1, inbox(teacher, "HAND_IN", sitting));
    jdbc.sql("UPDATE inbox_item SET read_at = now() WHERE recipient_id = ? AND target_id = ?")
        .param(teacher.id())
        .param(sitting.id())
        .update();
    val round = api.json(api.get(teacher, ROUNDS + "/" + roundOf(sitting)), 200);
    for (int number = 1; number <= 2; number++) {
      val body = new HashMap<String, Object>();
      body.put("gradeNumber", number);
      body.put("reason", "Marked");
      body.put("items", List.of(Map.of("questionRevisionId", essay, "points", number - 1)));
      api.json(api.post(teacher, "/api/exam-attempts/" + sitting.id() + "/grades", body), 200);
      api.json(
          api.post(
              teacher,
              path(round) + "/releases",
              Map.of(
                  "papers",
                  List.of(
                      Map.of(
                          "studentId",
                          sitting.student().id().toString(),
                          "attemptId",
                          String.valueOf(sitting.id()),
                          "gradeNumber",
                          number + 1)))),
          200);
    }
    val released = notices(sitting.id(), 1);
    assertEquals(2, released.size());

    // When the newer release arrives first and everything is then sent again
    deliver(released.getLast());
    deliver(released.getFirst());
    deliver(released.getLast());
    deliver(released.getFirst());
    deliver(handedIn);

    // Then each release is told once, and the notice the teacher read stays read
    assertEquals(2, inbox(sitting.student(), "RESULT_RELEASED", sitting));
    assertEquals(1, inbox(teacher, "HAND_IN", sitting));
    assertEquals(
        0,
        jdbc.sql(
                "SELECT count(*) FROM inbox_item"
                    + " WHERE recipient_id = ? AND target_id = ? AND read_at IS NULL")
            .param(teacher.id())
            .param(sitting.id())
            .query(Integer.class)
            .single());
  }

  /** The paper's stored events, oldest first, after skipping the first ones. */
  private List<EventEnvelope> notices(final long attemptId, final int skip) {
    return jdbc.sql(
            "SELECT event_id, event_type, event_version, aggregate_type, aggregate_id,"
                + " created_at, payload::text AS payload FROM outbox_event"
                + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ? ORDER BY id"
                + " OFFSET ?")
        .param(String.valueOf(attemptId))
        .param(skip)
        .query(
            (row, index) ->
                new EventEnvelope(
                    row.getObject("event_id", UUID.class),
                    row.getString("event_type"),
                    row.getInt("event_version"),
                    row.getString("aggregate_type"),
                    row.getString("aggregate_id"),
                    null,
                    row.getTimestamp("created_at").toInstant(),
                    "trellis",
                    null,
                    null,
                    null,
                    json.readTree(row.getString("payload"))))
        .list();
  }

  private HttpResponse<String> deliver(final EventEnvelope event) {
    val message =
        new IncomingMessage(
            "replay", -1, -1, event.aggregateId(), json.writeValueAsBytes(event), Map.of());
    handlers.stream()
        .filter(handler -> handler.eventType().equals(event.eventType()))
        .forEach(handler -> dispatcher.deliver(handler, message));
    return null;
  }

  private int inbox(final Person recipient, final String kind, final Sitting sitting) {
    return jdbc.sql(
            "SELECT count(*) FROM inbox_item"
                + " WHERE recipient_id = ? AND kind = ? AND target_id = ?")
        .param(recipient.id())
        .param(kind)
        .param(sitting.id())
        .query(Integer.class)
        .single();
  }

  private long roundOf(final Sitting sitting) {
    return jdbc.sql("SELECT round_id FROM exam_attempt WHERE id = ?")
        .param(sitting.id())
        .query(Long.class)
        .single();
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return assign(examId, settings);
  }

  private JsonNode assign(final String exam, final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", exam, "settings", settings)), 201);
  }

  private JsonNode assignReleasing(final String name) throws Exception {
    val exam =
        api.json(
                api.post(
                    teacher,
                    AssessmentApi.EXAMS,
                    AssessmentApi.exam("Marked whole", written(1, singleChoice("one")))),
                201)
            .path("id")
            .asString();
    return assign(exam, with(settings(name, classId), "releaseAtHandIn", true));
  }

  private Person join(final Person student) throws Exception {
    api.join(teacher, classId, student);
    return student;
  }

  private List<Sitting> sittings(final JsonNode round, final int count) throws Exception {
    val sittings = new ArrayList<Sitting>();
    for (int i = 0; i < count; i++) {
      val student = join(api.student());
      val id = attempts.started(student, round).path("id").asString();
      sittings.add(
          new Sitting(student, api.json(api.get(student, AttemptApi.ATTEMPTS + "/" + id), 200)));
    }
    return sittings;
  }

  /** A hand-in of every paper with its right answers and an essay. */
  private List<Callable<HttpResponse<String>>> handIns(final List<Sitting> sittings) {
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (val sitting : sittings) {
      val answers = new ArrayList<Object>(List.of(rightAnswers(sitting.paper())));
      answers.add(to(sitting.paper(), "essay", Map.of("text", "Because")));
      calls.add(() -> attempts.handIn(sitting.student(), sitting.paper(), answers));
    }
    return calls;
  }

  /** A command of the teacher, holding the round's version as it is now. */
  private Callable<HttpResponse<String>> command(
      final JsonNode round, final String name, final Object body) throws Exception {
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    return () -> api.command(teacher, path(round) + "/" + name, version, body);
  }

  private HttpResponse<String> runClockJob() {
    settleDueAttempts.execute(RequestContext.system("test", clock));
    return null;
  }

  private HttpResponse<String> onDevice(
      final Person student,
      final String method,
      final String target,
      final String device,
      final Object body)
      throws Exception {
    return http.request(
        port, method, target, student.token(), body, Map.of(HttpHeaderNames.EXAM_DEVICE, device));
  }

  private static String newDevice() {
    return UUID.randomUUID().toString();
  }

  /** Runs the call while the database refuses any new row of the table for that paper. */
  private <T> T refusing(final String table, final Sitting sitting, final Callable<T> call)
      throws Exception {
    jdbc.sql(
            "CREATE FUNCTION refuse_row() RETURNS trigger LANGUAGE plpgsql AS"
                + " $$ BEGIN RAISE EXCEPTION 'refused'; END $$")
        .update();
    try {
      jdbc.sql(
              "CREATE TRIGGER refuse_row BEFORE INSERT ON %s FOR EACH ROW".formatted(table)
                  + " WHEN (NEW.attempt_id = %d) EXECUTE FUNCTION refuse_row()"
                      .formatted(sitting.id()))
          .update();
      return call.call();
    } finally {
      jdbc.sql("DROP FUNCTION refuse_row() CASCADE").update();
    }
  }

  private void assertHandedInOnce(final Sitting sitting, final JsonNode receipt) {
    assertEquals("HANDED_IN", state(sitting));
    assertEquals(
        1,
        count(
            "SELECT count(*) FROM exam_attempt_event WHERE kind = 'HANDED_IN' AND attempt_id = ?",
            String.valueOf(sitting.id())));
    assertEquals(1, count("exam_grade", sitting));
    if (receipt != null) {
      assertEquals(String.valueOf(sitting.id()), receipt.path("attemptId").asString());
    }
    // The teacher is told about a paper that waits for them, once, and about no other.
    val waiting =
        jdbc.sql("SELECT pending_count FROM exam_grade WHERE attempt_id = ?")
            .param(sitting.id())
            .query(Integer.class)
            .single();
    assertEquals(waiting > 0 ? 1 : 0, notices(sitting));
  }

  private String state(final Sitting sitting) {
    return jdbc.sql("SELECT state FROM exam_attempt WHERE id = ?")
        .param(sitting.id())
        .query(String.class)
        .single();
  }

  private BigDecimal score(final Sitting sitting) {
    return jdbc.sql("SELECT score FROM exam_grade WHERE attempt_id = ?")
        .param(sitting.id())
        .query(BigDecimal.class)
        .single();
  }

  private int count(final String table, final Sitting sitting) {
    return count(
        "SELECT count(*) FROM " + table + " WHERE attempt_id = ?", String.valueOf(sitting.id()));
  }

  private int count(final String sql, final String attemptId) {
    return jdbc.sql(sql).param(Long.parseLong(attemptId)).query(Integer.class).single();
  }

  private int attemptsOf(final Person student, final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_attempt WHERE student_id = ? AND round_id = ?")
        .param(student.id())
        .param(Long.parseLong(round.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int notices(final Sitting sitting) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_event"
                + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = ?")
        .param(String.valueOf(sitting.id()))
        .query(Integer.class)
        .single();
  }

  private static List<HttpResponse<String>> race(final List<Callable<HttpResponse<String>>> calls)
      throws Exception {
    val gate = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(calls.size())) {
      val running = new ArrayList<Future<HttpResponse<String>>>();
      for (val call : calls) {
        running.add(
            pool.submit(
                () -> {
                  gate.await();
                  return call.call();
                }));
      }
      gate.countDown();
      val results = new ArrayList<HttpResponse<String>>();
      for (val future : running) {
        results.add(future.get());
      }
      return results;
    }
  }
}
