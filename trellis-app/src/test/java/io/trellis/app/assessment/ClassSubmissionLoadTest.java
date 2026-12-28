package io.trellis.app.assessment;

import static io.trellis.app.assessment.AttemptApi.rightAnswers;
import static io.trellis.app.assessment.AttemptApi.to;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.settings;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.micrometer.core.instrument.MeterRegistry;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/**
 * A whole class starting, saving and handing in at the same moment, with far more requests at once
 * than the database has connections. A guard against a request that needs a second connection or
 * waits on another's lock, not a capacity measurement.
 */
@Slf4j
@SecurityTestContext
@RequiredArgsConstructor
class ClassSubmissionLoadTest {
  private static final int STUDENTS = 50;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final MeterRegistry meters;

  private record Timed(HttpResponse<String> response, long millis) {}

  @Test
  void fiftyStudentsStartSaveAndHandInTogether() throws Exception {
    // Given
    val api = new RoundApi(http, identities, port);
    val attempts = new AttemptApi(api);
    val teacher = api.teacher();
    val classId = api.createClass(teacher, "Full class");
    val students = new ArrayList<Person>();
    for (int i = 0; i < STUDENTS; i++) {
      val student = api.student();
      api.join(teacher, classId, student);
      students.add(student);
    }
    val round =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of(
                    "questionSetId",
                    attempts.createFullExam(teacher),
                    "settings",
                    settings("All at once", classId))),
            201);
    val timeouts = connectionTimeouts();

    // When everyone starts
    val starts =
        together(
            "start",
            students.stream()
                .<Callable<HttpResponse<String>>>map(
                    student -> () -> attempts.start(student, round))
                .toList());
    val papers = new ArrayList<JsonNode>();
    for (int i = 0; i < STUDENTS; i++) {
      val id = api.json(starts.get(i), 200).path("id").asString();
      papers.add(api.json(api.get(students.get(i), AttemptApi.ATTEMPTS + "/" + id), 200));
    }

    // And saves
    val saves = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < STUDENTS; i++) {
      val student = students.get(i);
      val paper = papers.get(i);
      val answers = new ArrayList<Object>(List.of(rightAnswers(paper)));
      answers.add(to(paper, "essay", Map.of("text", "Essay " + i)));
      saves.add(() -> attempts.save(student, paper, answers.toArray()));
    }
    for (val saved : together("save", saves)) {
      assertEquals(8, api.json(saved, 200).path("items").size());
    }

    // And hands in
    val handIns = new ArrayList<Callable<HttpResponse<String>>>();
    for (int i = 0; i < STUDENTS; i++) {
      val student = students.get(i);
      val paper = papers.get(i);
      handIns.add(() -> attempts.handIn(student, paper, null));
    }
    val receipts = together("hand-in", handIns);

    // Then every receipt is that student's whole paper, graded once
    for (int i = 0; i < STUDENTS; i++) {
      val receipt = api.json(receipts.get(i), 200);
      assertEquals(papers.get(i).path("id").asString(), receipt.path("attemptId").asString());
      assertEquals("STUDENT", receipt.path("kind").asString());
      assertEquals(8, receipt.path("answeredCount").asInt());
    }
    assertEquals(
        STUDENTS,
        jdbc.sql(
                "SELECT count(*) FROM exam_grade g JOIN exam_attempt a ON a.id = g.attempt_id"
                    + " WHERE a.round_id = ? AND g.score = 7 AND g.pending_count = 1")
            .param(Long.parseLong(round.path("id").asString()))
            .query(Integer.class)
            .single());
    assertEquals(timeouts, connectionTimeouts(), "A request found no connection in the pool");
  }

  private double connectionTimeouts() {
    return meters.get("hikaricp.connections.timeout").counter().count();
  }

  /** Sends all at the same moment, refusing any server error, and logs how long they took. */
  private List<HttpResponse<String>> together(
      final String step, final List<Callable<HttpResponse<String>>> calls) throws Exception {
    val gate = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(calls.size())) {
      val running = new ArrayList<Future<Timed>>();
      for (val call : calls) {
        running.add(
            pool.submit(
                () -> {
                  gate.await();
                  val from = System.nanoTime();
                  val response = call.call();
                  return new Timed(response, Duration.ofNanos(System.nanoTime() - from).toMillis());
                }));
      }
      val from = System.nanoTime();
      gate.countDown();
      val timed = new ArrayList<Timed>();
      for (val future : running) {
        timed.add(future.get());
      }
      val whole = Duration.ofNanos(System.nanoTime() - from).toMillis();
      val times = timed.stream().mapToLong(Timed::millis).sorted().toArray();
      log.info(
          "{} by {} at once: all in {} ms; median {} ms, p95 {} ms, slowest {} ms",
          step,
          times.length,
          whole,
          times[times.length / 2],
          times[times.length * 95 / 100],
          times[times.length - 1]);
      val responses = timed.stream().map(Timed::response).toList();
      responses.forEach(
          response -> assertEquals(200, response.statusCode(), step + ": " + response.body()));
      return responses;
    }
  }
}
