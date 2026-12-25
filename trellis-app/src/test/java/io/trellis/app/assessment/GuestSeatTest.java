package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.essay;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.forStudents;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.application.attempt.port.AttemptRepository;
import io.trellis.assessment.application.round.port.RoundRepository;
import io.trellis.assessment.application.round.port.RoundStandingQueries;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.attempt.model.AttemptAnswer;
import io.trellis.assessment.domain.attempt.model.ExamAttempt;
import io.trellis.assessment.domain.round.model.RoundAction;
import io.trellis.assessment.domain.round.model.RoundParticipant;
import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.assessment.infrastructure.persistence.link.ExamRoundGuestEntity;
import io.trellis.assessment.infrastructure.persistence.link.ExamRoundGuestJpaRepository;
import io.trellis.common.time.MutableClock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/**
 * A guest's seat beside a class student's. No endpoint makes one yet, so it is stored through the
 * repositories, and the teacher reads the round as usual.
 */
@SecurityTestContext
@RequiredArgsConstructor
class GuestSeatTest {
  private static final String PAPERS = "/api/exam-attempts/";
  private static final String GRADEBOOK = "/api/gradebook";
  private static final String GUEST_NAME = "Guest Lan";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final PlatformTransactionManager transactions;
  private final RoundRepository rounds;
  private final AttemptRepository attemptRepository;
  private final RoundStandingQueries standings;
  private final ExamRoundGuestJpaRepository guests;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWithOneStudent() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    val body =
        new java.util.HashMap<>(
            exam("Mixed", written(1, singleChoice("one")), written(2, essay("why"))));
    body.put("essayRubricLabel", "Rubric");
    examId = api.json(api.post(teacher, AssessmentApi.EXAMS, body), 201).path("id").asString();
  }

  @Test
  void aGuestIsInEveryTeacherReadBesideTheClassStudent() throws Exception {
    // Given: a class student who handed in and a guest still writing.
    val round = assign(settings("Open day", classId));
    val roundId = Long.valueOf(round.path("id").asString());
    val own = attempts.started(student, round);
    api.json(attempts.handIn(student, own, null), 200);
    val guest = Taker.guest(storeGuest(roundId, "lan@example.test"));
    val paper = startGuestPaper(round, guest, Long.valueOf(questionId(own, "one")));

    final Long essayQuestion = Long.valueOf(questionId(own, "why"));
    tx(
        () -> {
          attemptRepository.saveAnswer(
              paper.id(),
              new AttemptAnswer(
                  essayQuestion,
                  new AnswerResponse(null, null, null, "Because.", null, null),
                  1,
                  clock.instant()));
          return null;
        });

    // When & Then: the running paper counts as taking, and is nobody's missing work.
    val running = api.json(api.get(teacher, path(round)), 200);
    assertEquals(2, running.path("participantCount").asInt());
    assertEquals(2, running.path("startedCount").asInt());
    assertEquals(1, running.path("takingCount").asInt());
    val writing = participant(round, GUEST_NAME);
    assertEquals("IN_PROGRESS", writing.path("status").asString());
    assertTrue(writing.path("studentId").isNull());
    assertTrue(writing.path("reachable").asBoolean());
    assertEquals(1, items(GRADEBOOK).size());
    tx(
        () -> {
          assertEquals(1, attemptRepository.countOf(roundId, guest));
          assertEquals(
              paper.id(), attemptRepository.lockRunning(roundId, guest).orElseThrow().id());
          assertEquals(1, attemptRepository.lockOfTakers(roundId, List.of(guest)).size());
          assertEquals(1, attemptRepository.ofTaker(guest, List.of(roundId)).size());
          return null;
        });

    // When: closing hands the guest's paper in and scores it.
    api.json(
        api.command(
            teacher,
            path(round) + "/close",
            running.path("version").asLong(),
            Map.of("reason", "Bell", "confirmRunning", true)),
        200);

    // Then: the paper, its automatic score and the notice without the guest's name.
    val read = api.json(api.get(teacher, PAPERS + paper.id()), 200);
    assertEquals(GUEST_NAME, read.path("name").asString());
    assertTrue(read.path("studentId").isNull());
    assertEquals(1, read.path("pendingCount").asInt());
    assertEquals(1, read.path("score").asInt());
    assertFalse(
        jdbc
            .sql("SELECT payload::text FROM outbox_event WHERE aggregate_id = :id")
            .param("id", paper.id().toString())
            .query(String.class)
            .list()
            .stream()
            .anyMatch(payload -> payload.contains(GUEST_NAME)));
    val essayId = questionId(read, "why");
    val graded =
        api.json(
            api.post(
                teacher,
                PAPERS + paper.id() + "/grades",
                Map.of(
                    "gradeNumber",
                    1,
                    "items",
                    List.of(Map.of("questionRevisionId", essayId, "points", "2")))),
            200);
    assertEquals("READY", graded.path("paperStatus").asString());
    assertEquals(3, graded.path("score").asInt());

    // Then: the gradebook rows, filters, paging and figures.
    val rows = items(GRADEBOOK);
    assertEquals(2, rows.size());
    val row = rowNamed(rows, GUEST_NAME);
    assertTrue(row.path("studentId").isNull());
    assertTrue(row.path("classId").isNull());
    assertEquals("lan@example.test", row.path("email").asString());
    assertEquals(10, row.path("scoreOutOfTen").asInt());
    assertEquals(1, items(GRADEBOOK + "?classId=" + classId).size());
    assertEquals(1, items(GRADEBOOK + "?q=guest%20lan").size());
    assertEquals(1, items(GRADEBOOK + "?q=lan%40example").size());
    val first = api.json(api.get(teacher, GRADEBOOK + "?first=1"), 200);
    val second =
        api.json(
            api.get(teacher, GRADEBOOK + "?first=1&after=" + first.path("nextCursor").asString()),
            200);
    assertFalse(
        first.path("items").path(0).path("name").equals(second.path("items").path(0).path("name")));
    val figures = api.json(api.get(teacher, GRADEBOOK + "/figures"), 200);
    assertEquals(2, figures.path("rows").asInt());
    assertEquals(2, figures.path("handedIn").asInt());

    // Then: what other parts read of the seat.
    tx(
        () -> {
          val handIns = standings.firstHandIns(List.of(roundId), List.of(guest), clock.instant());
          assertEquals(List.of(guest), handIns.stream().map(found -> found.taker()).toList());
          assertEquals(2, attemptRepository.answersOf(paper.id()).size());
          assertTrue(attemptRepository.hasPaperWith(guest, List.of(Long.valueOf(essayId))));
          return null;
        });

    // When & Then: a restricted guest keeps their seat but leaves the gradebook.
    tx(
        () -> {
          rounds.saveParticipant(
              roundId,
              new RoundParticipant(
                  guest, RoundSeatEntry.LINK, "Lan B", clock.instant(), null, null),
              clock.instant());
          rounds.record(
              roundId, teacher.id(), RoundAction.RESTRICTED, guest, "Test", clock.instant());
          return null;
        });
    assertEquals("RESTRICTED", participant(round, GUEST_NAME).path("status").asString());
    assertEquals("Lan B", participant(round, GUEST_NAME).path("alias").asString());
    assertEquals(1, items(GRADEBOOK).size());
    tx(
        () -> {
          assertEquals(1, standings.barred(List.of(roundId), List.of(guest)).size());
          assertEquals(guest, rounds.participationOf(guest, List.of(roundId)).get(roundId).taker());
          rounds.invalidateParticipant(roundId, guest, clock.instant());
          return null;
        });
    assertFalse(participant(round, GUEST_NAME).path("voidedAt").isNull());
  }

  @Test
  void aGuestJoinsARoundForChosenStudents() throws Exception {
    // Given
    val round = assign(forStudents(settings("Chosen"), student));
    val guest = Taker.guest(storeGuest(Long.valueOf(round.path("id").asString()), null));
    val paper = startGuestPaper(round, guest, null);

    // When
    tx(
        () -> {
          attemptRepository.update(
              attemptRepository
                  .lockById(paper.id())
                  .orElseThrow()
                  .handedIn(
                      io.trellis.assessment.api.dto.HandInKind.STUDENT,
                      clock.instant(),
                      clock.instant()));
          return null;
        });

    // Then
    assertEquals(2, api.json(api.get(teacher, path(round)), 200).path("participantCount").asInt());
    assertEquals("HANDED_IN", participant(round, GUEST_NAME).path("status").asString());
    assertEquals(2, items(GRADEBOOK).size());
  }

  @Test
  void theDatabaseKeepsEachSeatToOnePersonAndOneRunningPaper() throws Exception {
    // Given
    val round = assign(settings("Constraints", classId));
    val roundId = Long.valueOf(round.path("id").asString());
    val guest = Taker.guest(storeGuest(roundId, null));
    startGuestPaper(round, guest, null);
    val row =
        "INSERT INTO exam_round_participant (round_id, student_id, guest_id, entry, created_at)"
            + " VALUES (%d, %s, %s, '%s', now())";
    val attempt =
        "INSERT INTO exam_attempt (round_id, student_id, guest_id, number, state,"
            + " question_set_revision, started_at, leave_count, version, created_at, updated_at)"
            + " VALUES (%d, %s, %s, %d, 'RUNNING', 1, now(), 0, 1, now(), now())";

    // When & Then
    refused(row.formatted(roundId, "null", guest.guestId(), "LINK"));
    refused(row.formatted(roundId, "null", "null", "LINK"));
    refused(row.formatted(roundId, "1", "2", "LINK"));
    refused(row.formatted(roundId, "null", "900000001", "AUDIENCE"));
    refused(row.formatted(roundId, "900000001", "null", "OTHER"));
    refused(attempt.formatted(roundId, "null", guest.guestId(), 1));
    refused(attempt.formatted(roundId, "null", guest.guestId(), 2));
    refused(attempt.formatted(roundId, "null", "null", 1));
    refused(attempt.formatted(roundId, "1", "2", 1));
    refused(
        "INSERT INTO exam_round_event (round_id, action, student_id, guest_id, created_at)"
            + " VALUES (1, 'RELEASED', 1, 2, now())");
    refused(
        "INSERT INTO exam_round_guest (round_id, link_id, created_at, last_seen_at, name,"
            + " token_hash, cleared_at) VALUES (1, 1, now(), now(), 'Lan', NULL, NULL)");
    refused(
        "INSERT INTO exam_round_guest (round_id, link_id, created_at, last_seen_at, email,"
            + " cleared_at) VALUES (1, 1, now(), now(), 'a@example.test', now())");
    val link =
        "INSERT INTO exam_round_link (round_id, code, enabled, created_by, created_at, retired_at)"
            + " VALUES (%d, '%s', %s, 1, now(), %s)";
    jdbc.sql(link.formatted(roundId, "ABC234", "true", "NULL")).update();
    refused(link.formatted(roundId, "ABC235", "false", "NULL"));
    refused(link.formatted(roundId + 1, "ABC234", "true", "NULL"));
    refused(link.formatted(roundId, "ABC236", "true", "now()"));
    refused(link.formatted(roundId + 2, "ABC10O", "true", "NULL"));
  }

  private void refused(final String insert) {
    assertThrows(DataIntegrityViolationException.class, () -> jdbc.sql(insert).update(), insert);
  }

  private <T> T tx(final java.util.function.Supplier<T> work) {
    return new TransactionTemplate(transactions).execute(status -> work.get());
  }

  private Long storeGuest(final Long roundId, final String email) {
    final ExamRoundGuestEntity row = new ExamRoundGuestEntity();
    final Instant now = clock.instant();
    row.setRoundId(roundId);
    row.setLinkId(1L);
    row.setCreatedAt(now);
    row.setLastSeenAt(now);
    row.setName(GUEST_NAME);
    row.setEmail(email);
    row.setTokenHash((UUID.randomUUID() + "-" + UUID.randomUUID()).substring(0, 64));
    return guests.save(row).getId();
  }

  /** A seat and a running paper with the right answer to the choice question. */
  private ExamAttempt startGuestPaper(final JsonNode round, final Taker guest, final Long choice) {
    val roundId = Long.valueOf(round.path("id").asString());
    return tx(
        () -> {
          final Instant now = clock.instant();
          rounds.lockParticipant(roundId, guest, now);
          rounds.markStarted(roundId, guest, now);
          final ExamAttempt created =
              attemptRepository.create(ExamAttempt.started(roundId, guest, 1, 1, null, now));
          if (choice != null) {
            attemptRepository.saveAnswer(
                created.id(),
                new AttemptAnswer(
                    choice,
                    new AnswerResponse(List.of("A"), null, null, null, null, null),
                    1,
                    now));
          }
          return created;
        });
  }

  private JsonNode assign(final Map<String, Object> settings) throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", with(settings, "maxAttempts", 2))),
        201);
  }

  private JsonNode participant(final JsonNode round, final String name) throws Exception {
    return rowNamed(items(path(round) + "/participants"), name);
  }

  private List<JsonNode> items(final String at) throws Exception {
    final List<JsonNode> items = new ArrayList<>();
    api.json(api.get(teacher, at), 200).path("items").forEach(items::add);
    return items;
  }

  private static JsonNode rowNamed(final List<JsonNode> rows, final String name) {
    return rows.stream()
        .filter(row -> row.path("name").asString().equals(name))
        .findFirst()
        .orElseThrow();
  }

  private static String questionId(final JsonNode paper, final String prompt) {
    for (final JsonNode section : paper.path("sections")) {
      for (final JsonNode question : section.path("questions")) {
        if (question.path("prompt").asString().equals(prompt)) {
          return question.path("questionRevisionId").asString();
        }
      }
    }
    throw new AssertionError("No question " + prompt);
  }
}
