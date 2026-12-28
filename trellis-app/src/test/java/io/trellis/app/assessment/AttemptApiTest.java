package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.ACCEPTED_ANSWER;
import static io.trellis.app.assessment.AttemptApi.EXPLANATION;
import static io.trellis.app.assessment.AttemptApi.questionId;
import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.media.MediaApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.random.SeededShuffle;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Starting, resuming and reading a paper, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class AttemptApiTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithAStudentAndAnExamOfEveryType() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Class A");
    api.join(teacher, classId, student);
    examId = attempts.createFullExam(teacher);
  }

  @Test
  void twentyStartsAtOnceGiveOneAttempt() throws Exception {
    // Given
    val round = assign(settings("Race", classId));
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < 20; i++) {
      calls.add(() -> attempts.start(student, round));
    }

    // When
    val responses = race(calls);

    // Then
    val ids =
        responses.stream()
            .map(response -> api.json(response, 200).path("id").asString())
            .distinct()
            .toList();
    assertEquals(1, ids.size());
    assertEquals(1, attemptsOf(round));
    assertEquals(1, api.json(api.get(teacher, path(round)), 200).path("startedCount").asInt());
  }

  @Test
  void startingAgainGivesBackTheRunningAttemptWithTheSameDeadlineAndOrder() throws Exception {
    // Given
    val round =
        assign(
            with(with(settings("R", classId), "shuffleQuestions", true), "shuffleOptions", true));
    val first = attempts.started(student, round);

    // When
    clock.advance(Duration.ofMinutes(5));
    val again = attempts.started(student, round);

    // Then
    assertEquals(first.path("id").asString(), again.path("id").asString());
    assertEquals(first.path("deadlineAt").asString(), again.path("deadlineAt").asString());
    assertEquals(first.path("sections"), again.path("sections"));
    assertEquals(
        clock.instant().minus(Duration.ofMinutes(5)).plus(Duration.ofMinutes(30)).toString(),
        first.path("deadlineAt").asString());
  }

  @Test
  void noAttemptIsLeftOnceTheAllowedOnesAreUsed() throws Exception {
    // Given
    val round =
        assign(with(with(settings("Two", classId), "durationMinutes", 1), "maxAttempts", 2));
    val first = attempts.started(student, round);
    clock.advance(Duration.ofMinutes(2));
    val second = attempts.started(student, round);
    clock.advance(Duration.ofMinutes(2));

    // When
    val refused = api.json(attempts.start(student, round), 409);

    // Then
    assertEquals("ATTEMPT_LIMIT_REACHED", refused.path("code").asString());
    assertNotEquals(first.path("id").asString(), second.path("id").asString());
    assertEquals(2, second.path("number").asInt());
    assertEquals(0, running(round));
  }

  @Test
  void theDeadlineIsTheFirstOfClosingDurationAndARefusingDueDate() throws Exception {
    // Given
    val closing = with(settings("Closing", classId), "closesAt", at(20));
    val due = with(with(settings("Due", classId), "closesAt", at(60)), "dueAt", at(10));
    val lateAllowed = with(due, "latePolicy", "UNTIL_CLOSE");

    // When / Then
    assertEquals(at(20), deadlineOf(closing));
    assertEquals(at(10), deadlineOf(due));
    assertEquals(at(30), deadlineOf(lateAllowed));
  }

  @Test
  void aPassedRefusingDueDateLeavesNoTimeToStart() throws Exception {
    val round = assign(with(with(settings("Past", classId), "closesAt", at(60)), "dueAt", at(10)));
    clock.advance(Duration.ofMinutes(11));

    val refused = api.json(attempts.start(student, round), 409);

    assertEquals("ATTEMPT_WINDOW_OVER", refused.path("code").asString());
    assertEquals(0, attemptsOf(round));
  }

  @Test
  void onlyAnOpenRoundIsStartedAndARestrictedStudentIsRefused() throws Exception {
    // Given
    val later =
        assign(with(with(settings("Later", classId), "opensAt", at(10)), "closesAt", at(60)));
    val barred = assign(settings("Barred", classId));
    api.json(
        api.post(
            teacher,
            path(barred) + "/participants/restrict",
            Map.of("studentIds", List.of(student.id().toString()), "reason", "Copying")),
        200);

    // When / Then
    assertEquals(
        "EXAM_ROUND_STATE", api.json(attempts.start(student, later), 409).path("code").asString());
    assertEquals(
        "ATTEMPT_NOT_ALLOWED",
        api.json(attempts.start(student, barred), 409).path("code").asString());
    api.json(attempts.start(api.student(), barred), 404);
  }

  @Test
  void anotherPersonsPaperIsNotFound() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Mine", classId)));
    val classmate = api.student();
    api.join(teacher, classId, classmate);

    // When / Then
    api.json(attempts.read(classmate, attempt), 404);
    api.json(attempts.read(api.teacherWhoAlsoLearns(), attempt), 404);
    api.json(attempts.read(teacher, attempt), 403);
    api.json(attempts.read(student, attempt), 200);
  }

  @Test
  void nobodyElseSavesHandsInOrReportsForARunningPaper() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Mine", classId)));
    val mine = AttemptApi.to(attempt, "short", Map.of("text", "mine"));
    api.json(attempts.save(student, attempt, mine), 200);
    val theirs = AttemptApi.to(attempt, "essay", Map.of("text", "theirs"));
    val leave = Map.of("clientEventId", "x", "kind", "LEFT");
    val classmate = api.student();
    api.join(teacher, classId, classmate);

    // When & Then
    for (val other : List.of(classmate, api.teacherWhoAlsoLearns())) {
      api.json(attempts.save(other, attempt, theirs), 404);
      api.json(attempts.handIn(other, attempt, List.of(theirs)), 404);
      api.json(attempts.leave(other, attempt, leave), 404);
      api.json(api.get(other, AttemptApi.path(attempt) + "/result"), 404);
    }
    api.json(attempts.save(teacher, attempt, theirs), 403);
    api.json(attempts.handIn(teacher, attempt, List.of(theirs)), 403);
    val anonymous =
        http.request(port, "POST", AttemptApi.path(attempt) + "/hand-in", null, List.of(theirs));
    assertEquals(401, anonymous.statusCode());
    assertEquals(
        1,
        jdbc.sql("SELECT count(*) FROM exam_attempt_answer WHERE attempt_id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query(Integer.class)
            .single());
    assertEquals(1, running(assignedRound(attempt)));
  }

  @Test
  void aRemovedStudentCanNoLongerReadSaveOrHandInTheRunningPaper() throws Exception {
    // Given
    val round = assign(settings("Removed", classId));
    val attempt = attempts.started(student, round);
    val kept = AttemptApi.to(attempt, "short", Map.of("text", "kept"));
    api.json(attempts.save(student, attempt, kept), 200);

    // When
    val path = RoundApi.CLASSES + "/" + classId + "/members/" + student.id();
    assertEquals(204, http.request(port, "DELETE", path, teacher.token(), null).statusCode());

    // Then
    val late = AttemptApi.to(attempt, "essay", Map.of("text", "late"));
    api.json(attempts.read(student, attempt), 404);
    api.json(attempts.save(student, attempt, late), 404);
    api.json(attempts.handIn(student, attempt, List.of(late)), 404);
    assertEquals(1, running(round));
    assertEquals(
        1,
        jdbc.sql("SELECT count(*) FROM exam_attempt_answer WHERE attempt_id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query(Integer.class)
            .single());
  }

  @Test
  void noResponseWithAPaperIsKeptByACacheAndNoneInPracticeHoldsAKey() throws Exception {
    // Given
    val round = assign(with(settings("Practice", classId), "mode", "PRACTICE"));

    // When
    val started = attempts.start(student, round);
    val attempt = api.json(started, 200);
    val saved =
        attempts.save(student, attempt, AttemptApi.to(attempt, "short", Map.of("text", "x")));
    val read = attempts.read(student, attempt);
    val list = api.get(student, AttemptApi.MINE);
    val handedIn = attempts.handIn(student, attempt, null);
    val after = attempts.read(student, attempt);
    val result = api.get(student, AttemptApi.path(attempt) + "/result");
    val exam = api.get(teacher, AssessmentApi.EXAMS + "/" + examId);

    // Then
    assertTrue(exam.body().contains(ACCEPTED_ANSWER));
    for (val response : List.of(started, saved, read, list, handedIn, after, result, exam)) {
      val cacheControl = response.headers().firstValue("Cache-Control").orElse("");
      assertTrue(cacheControl.contains("no-store"), response.uri() + " " + cacheControl);
    }
    for (val response : List.of(started, saved, read, list, handedIn, after, result)) {
      assertFalse(response.body().contains(EXPLANATION), response.uri().toString());
      assertFalse(response.body().contains(ACCEPTED_ANSWER), response.uri().toString());
    }
  }

  @Test
  void theLogsOfAWholePaperHoldNoKeyAndNoExplanation() throws Exception {
    // Given
    val root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    val own = (Logger) LoggerFactory.getLogger("io.trellis");
    val level = own.getLevel();
    val logs = new ListAppender<ILoggingEvent>();
    logs.start();
    root.addAppender(logs);
    own.setLevel(Level.DEBUG);

    // When: authoring, sitting, a refused save and reading what is not yet released
    try {
      examId = attempts.createFullExam(teacher);
      val attempt = attempts.started(student, assign(settings("Logs", classId)));
      api.json(attempts.save(student, attempt, Map.of("questionRevisionId", "nope")), 422);
      api.json(attempts.handIn(student, attempt, List.of(rightAnswers(attempt))), 200);
      api.json(api.get(student, AttemptApi.path(attempt) + "/result"), 200);
      api.json(api.get(student, AssessmentApi.EXAMS + "/" + examId), 403);
    } finally {
      own.setLevel(level);
      root.detachAppender(logs);
    }

    // Then
    assertFalse(logs.list.isEmpty());
    for (val event : List.copyOf(logs.list)) {
      val line =
          event.getFormattedMessage()
              + event.getMDCPropertyMap()
              + event.getKeyValuePairs()
              + ThrowableProxyUtil.asString(event.getThrowableProxy());
      assertFalse(line.contains(EXPLANATION), line);
      assertFalse(line.contains(ACCEPTED_ANSWER), line);
    }
  }

  @Test
  void noResponseToTheStudentHoldsAKeyOrAnExplanation() throws Exception {
    // Given
    val round = assign(settings("Secret", classId));

    // When
    val started = attempts.start(student, round);
    val read = attempts.read(student, api.json(started, 200));

    // Then
    for (val response : List.of(started, read)) {
      assertEquals(8, api.json(response, 200).path("sections").path(0).path("questions").size());
      for (val secret :
          List.of(
              EXPLANATION,
              ACCEPTED_ANSWER,
              "answerKey",
              "explanation",
              "correct",
              "statementIsTrue",
              "acceptedAnswers")) {
        assertFalse(response.body().contains(secret), secret);
      }
    }
  }

  @Test
  void theOptionsKeepTheStoredOrderAndSectionsStay() throws Exception {
    // Given
    val round = assign(with(settings("Shuffled", classId), "shuffleOptions", true));

    // When
    val attempt = attempts.started(student, round);

    // Then
    val question = attempt.path("sections").path(0).path("questions").path(0);
    assertEquals("SINGLE_CHOICE", question.path("type").asString());
    val shown = new ArrayList<String>();
    question.path("content").path("options").forEach(o -> shown.add(o.path("id").asString()));
    val expected =
        SeededShuffle.shuffled(
            attempt.path("id").asString()
                + ":options:"
                + question.path("questionRevisionId").asString(),
            List.of("A", "B", "C"));
    assertEquals(expected, shown);
    assertTrue(attempt.path("answers").isEmpty());
  }

  @Test
  void aPictureOfThePaperOpensToTheStudentSittingItButNotOneOfTheExplanation() throws Exception {
    // Given
    val pictures = new MediaApi(http, port);
    val inPrompt = upload(pictures);
    val inExplanation = upload(pictures);
    val body = new HashMap<>(AssessmentApi.singleChoice("See ![p](img:" + inPrompt + ")"));
    body.put("explanation", "![e](img:" + inExplanation + ")");
    examId =
        api.json(
                api.post(
                    teacher,
                    AssessmentApi.EXAMS,
                    AssessmentApi.exam("Pictures", AssessmentApi.written(1, body))),
                201)
            .path("id")
            .asString();
    val round = assign(settings("Pictures", classId));
    api.json(pictures.url(student.token(), inPrompt), 404);

    // When
    attempts.started(student, round);

    // Then
    api.json(pictures.url(student.token(), inPrompt), 200);
    api.json(pictures.url(student.token(), inExplanation), 404);
    api.json(pictures.url(api.student().token(), inPrompt), 404);
  }

  @Test
  void anAnswerOfEveryTypeIsKeptAndComesBackWithThePaper() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Answers", classId)));
    val given =
        Map.of(
            "single", Map.<String, Object>of("optionIds", List.of("B")),
            "multiple", Map.<String, Object>of("optionIds", List.of("A", "C")),
            "truth", Map.<String, Object>of("value", false),
            "group",
                Map.<String, Object>of(
                    "statementAnswers", List.of(Map.of("statementId", "s1", "value", false))),
            "short", Map.<String, Object>of("text", "Ha Noi"),
            "pair",
                Map.<String, Object>of(
                    "pairs",
                    List.of(
                        Map.of(
                            "leftId",
                            "l1",
                            "rightId",
                            questionOf(attempt, "PAIR")
                                .path("content")
                                .path("rightEntries")
                                .path(0)
                                .path("id")
                                .asString()))),
            "ordering", Map.<String, Object>of("orderedIds", orderingIds(attempt)),
            "essay", Map.<String, Object>of("text", "Long answer"));
    val answers =
        given.entrySet().stream()
            .map(e -> AttemptApi.answer(questionId(attempt, e.getKey()), e.getValue(), 0))
            .toArray();

    // When
    api.json(attempts.save(student, attempt, answers), 200);
    val read = api.json(attempts.read(student, attempt), 200);

    // Then
    assertEquals(8, read.path("answers").size());
    for (val saved : read.path("answers")) {
      assertEquals(1, saved.path("version").asInt());
    }
  }

  @Test
  void aSaveBasedOnAnOlderVersionDoesNotOverwriteTheNewerAnswer() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Tabs", classId)));
    val id = questionId(attempt, "short");
    api.json(attempts.save(student, attempt, text(id, "first", 0)), 200);
    api.json(attempts.save(student, attempt, text(id, "second", 1)), 200);

    // When
    val stale =
        api.json(attempts.save(student, attempt, text(id, "from another tab", 1)), 200)
            .path("items")
            .path(0);

    // Then
    assertTrue(stale.path("stale").asBoolean());
    assertEquals(2, stale.path("version").asInt());
    assertEquals("second", stale.path("response").path("text").asString());
    val read = api.json(attempts.read(student, attempt), 200);
    assertEquals("second", read.path("answers").path(0).path("response").path("text").asString());
  }

  @Test
  void anAnswerThatDoesNotFitThePaperIsRefusedAndNothingIsStored() throws Exception {
    // Given
    val attempt = attempts.started(student, assign(settings("Bad", classId)));
    val good = text(questionId(attempt, "short"), "kept?", 0);
    val single = questionId(attempt, "single");

    // When / Then
    for (val bad :
        List.of(
            AttemptApi.answer("999999", Map.of("text", "x"), 0),
            AttemptApi.answer(single, Map.of("optionIds", List.of("A", "B")), 0),
            AttemptApi.answer(single, Map.of("optionIds", List.of("Z")), 0),
            AttemptApi.answer(single, Map.of("text", "A"), 0),
            text(questionId(attempt, "essay"), "a".repeat(20_001), 0))) {
      assertEquals(
          "ATTEMPT_INVALID",
          api.json(attempts.save(student, attempt, good, bad), 422).path("code").asString());
    }
    assertTrue(api.json(attempts.read(student, attempt), 200).path("answers").isEmpty());
  }

  @Test
  void theListFollowsThePaperFromStartToHandIn() throws Exception {
    // Given
    val round = assign(settings("Status", classId));
    val before = mine();
    val attempt = attempts.started(student, round);
    val running = mine();

    // When
    val receipt =
        api.json(
            attempts.handIn(
                student, attempt, List.of(text(questionId(attempt, "short"), "done", 0))),
            200);
    val after = mine();

    // Then
    assertEquals("TO_DO", before.path("status").asString());
    assertTrue(before.path("canStart").asBoolean());
    assertEquals("IN_PROGRESS", running.path("status").asString());
    assertEquals(attempt.path("id").asString(), running.path("runningAttemptId").asString());
    assertEquals("HANDED_IN", after.path("status").asString());
    assertEquals(1, after.path("attemptsUsed").asInt());
    assertFalse(after.path("canStart").asBoolean());
    assertEquals(1, receipt.path("answeredCount").asInt());
    assertEquals("STUDENT", receipt.path("kind").asString());
    assertTrue(running.path("lastHandedInAt").asString("").isEmpty());
    assertTrue(running.path("lastHandInKind").asString("").isEmpty());
    val detail =
        api.json(api.get(student, AttemptApi.MINE + "/" + round.path("id").asString()), 200)
            .path("item");
    for (val item : List.of(after, detail)) {
      assertEquals(receipt.path("handedInAt").asString(), item.path("lastHandedInAt").asString());
      assertEquals("STUDENT", item.path("lastHandInKind").asString());
    }
    assertEquals(
        "HANDED_IN",
        api.json(api.get(teacher, path(round) + "/participants"), 200)
            .path("items")
            .path(0)
            .path("status")
            .asString());
    api.json(
        api.post(
            teacher,
            path(round) + "/reminders",
            Map.of("studentIds", List.of(student.id().toString()), "text", "Hand in")),
        409);
    assertEquals(receipt, api.json(attempts.handIn(student, attempt, null), 200));
    assertEquals(
        "ATTEMPT_OVER",
        api.json(attempts.save(student, attempt, text(questionId(attempt, "short"), "x", 1)), 409)
            .path("code")
            .asString());
  }

  private JsonNode mine() throws Exception {
    return api.json(api.get(student, AttemptApi.MINE), 200).path("items").path(0);
  }

  private JsonNode assignedRound(final JsonNode attempt) throws Exception {
    val roundId =
        jdbc.sql("SELECT round_id FROM exam_attempt WHERE id = ?")
            .param(Long.parseLong(attempt.path("id").asString()))
            .query(Long.class)
            .single();
    return api.json(api.get(teacher, ROUNDS + "/" + roundId), 200);
  }

  private static Map<String, Object> text(
      final String questionRevisionId, final String text, final long baseVersion) {
    return AttemptApi.answer(questionRevisionId, Map.of("text", text), baseVersion);
  }

  private static List<String> orderingIds(final JsonNode attempt) {
    val ids = new ArrayList<String>();
    questionOf(attempt, "ORDERING")
        .path("content")
        .path("items")
        .forEach(item -> ids.add(item.path("id").asString()));
    return ids;
  }

  private static JsonNode questionOf(final JsonNode attempt, final String type) {
    for (val question : attempt.path("sections").path(0).path("questions")) {
      if (question.path("type").asString().equals(type)) {
        return question;
      }
    }
    throw new AssertionError("No question of type " + type);
  }

  private String upload(final MediaApi pictures) throws Exception {
    return pictures.upload(teacher.token(), MediaApi.PNG, MediaApi.png(4, 4)).path("id").asString();
  }

  private String at(final int minutes) {
    return clock
        .instant()
        .truncatedTo(ChronoUnit.MICROS)
        .plus(Duration.ofMinutes(minutes))
        .toString();
  }

  private String deadlineOf(final Map<String, Object> settings) throws Exception {
    return attempts.started(student, assign(settings)).path("deadlineAt").asString();
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    Map<String, Object> wanted = settings;
    if (wanted.containsKey("closesAt") && !wanted.containsKey("opensAt")) {
      wanted = with(wanted, "opensAt", at(0));
    }
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private int attemptsOf(final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_attempt WHERE round_id = ?")
        .param(Long.parseLong(round.path("id").asString()))
        .query(Integer.class)
        .single();
  }

  private int running(final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_attempt WHERE round_id = ? AND state = 'RUNNING'")
        .param(Long.parseLong(round.path("id").asString()))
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
