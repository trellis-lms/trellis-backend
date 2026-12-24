package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.ACCEPTED_ANSWER;
import static io.trellis.app.assessment.AttemptApi.EXPLANATION;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
