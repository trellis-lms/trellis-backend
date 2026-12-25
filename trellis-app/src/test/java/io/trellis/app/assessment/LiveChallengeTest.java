package io.trellis.app.assessment;

import static io.trellis.app.assessment.LiveApi.LIVE;
import static io.trellis.app.assessment.LiveApi.MINE;
import static io.trellis.app.assessment.LiveApi.answer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.assessment.application.livechallenge.port.LiveChallengeRepository;
import io.trellis.assessment.application.livechallenge.runtime.LiveRooms;
import io.trellis.assessment.application.livechallenge.usecase.room.ExpireLiveChallengesUseCase;
import io.trellis.common.context.RequestContext;
import io.trellis.common.time.MutableClock;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

/**
 * Live class challenges through the real socket. The clock is frozen, so a test says exactly when
 * an answer arrives and when a question's time is up.
 */
@SecurityTestContext
@RequiredArgsConstructor
class LiveChallengeTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final LiveRooms rooms;
  private final LiveChallengeRepository repository;
  private final PlatformTransactionManager transactions;
  private final ExpireLiveChallengesUseCase expire;
  private final JdbcClient jdbc;
  private LiveApi live;

  @BeforeEach
  void aTeacherWithAClass() throws Exception {
    clock.freeze();
    live = new LiveApi(http, identities, port, clock);
  }

  @AfterEach
  void leaveNoRoomRunning() {
    live.close();
    rooms.stopAll();
  }

  @Test
  void aGameScoresBySpeedAndKeepsTheKeyUntilEachQuestionCloses() throws Exception {
    // Given
    val first = live.student();
    val second = live.student();
    val room =
        live.http()
            .json(
                live.http().post(live.teacher, LIVE, live.request(live.mixedExam(), true, true)),
                201);
    assertEquals(3, room.path("questionCount").asInt());
    assertEquals(1, room.path("skippedCount").asInt());
    val roomId = room.path("id").asString();
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(first, roomId);
    val two = live.enter(second, roomId);

    // When question 1 is open
    live.open(host, 1, one, two);
    clock.advance(Duration.ofSeconds(1));
    answer(one, 1, "A");
    val accepted = one.await("answer.accepted");
    answer(one, 1, "B");
    assertEquals(accepted, one.await("answer.accepted"));

    // Then nothing sent so far tells the key, whoever reads it
    for (final LiveClient client : List.of(host, one, two)) {
      val sent = client.transcript();
      assertFalse(sent.contains("correctChoices"), sent);
      assertFalse(sent.contains(LiveApi.EXPLANATION), sent);
      assertFalse(sent.contains("\"correct\""), sent);
    }

    // When the last answer arrives
    clock.advance(Duration.ofSeconds(4));
    answer(two, 1, "B");
    val closedOne = one.await("question.closed");
    val closedTwo = two.await("question.closed");

    // Then the question closes at once; one second of twenty is worth 975
    assertEquals("A", closedOne.path("correctChoices").path(0).asString());
    assertEquals(975, closedOne.path("you").path("earned").asInt());
    assertEquals(1, closedOne.path("you").path("rank").asInt());
    assertEquals(0, closedTwo.path("you").path("earned").asInt());
    assertEquals(2, closedTwo.path("you").path("rank").asInt());
    assertEquals(2, closedOne.path("answeredCount").asInt());
    answer(two, 1, "A");
    assertEquals("B", two.await("answer.accepted").path("choices").path(0).asString());

    // When the teacher presses next twice
    host.await("question.closed");
    live.open(host, 2, one, two);
    live.host(host, "host.next", "REVEAL", 1);

    // Then the second press changes nothing
    assertEquals(2, host.await("room.snapshot").path("position").asInt());

    // Multiple choice is all or nothing
    answer(one, 2, "C", "A");
    answer(two, 2, "A");
    assertEquals(1000, one.await("question.closed").path("you").path("earned").asInt());
    assertEquals(0, two.await("question.closed").path("you").path("earned").asInt());

    // An answer to an earlier question is refused
    live.open(host, 3, one, two);
    answer(two, 1, "A");
    assertEquals("TOO_LATE", two.await("answer.refused").path("reason").asString());

    // Finishing while the question is open counts it
    answer(two, 3, "true");
    two.await("answer.accepted");
    live.host(host, "host.finish", "OPEN", 3);
    host.await("question.closing");
    clock.advance(Duration.ofSeconds(1));
    val finished = one.await("room.finished");
    assertEquals(1975, finished.path("you").path("points").asInt());
    assertEquals(4004, one.closeCode());
    assertEquals(4004, host.closeCode());

    val results = live.read(live.teacher, LIVE + "/" + roomId).path("results");
    assertEquals(3, results.path("questions").size());
    assertEquals(1975, results.path("players").path(0).path("points").asInt());
    assertEquals(1000, results.path("players").path(1).path("points").asInt());
    val mine = live.read(second, MINE + "/" + roomId).path("result");
    assertEquals(2, mine.path("rank").asInt());
    assertEquals(3, mine.path("answers").size());
    assertEquals(1, live.read(second, MINE).path("items").size());
    live.http().json(live.http().get(live.outsider(), MINE + "/" + roomId), 404);
    live.http().json(live.http().get(live.anotherTeacher(), LIVE + "/" + roomId), 404);
  }

  @Test
  void anAnswerJustAfterTheBellCountsAndOneAfterTheCutoffDoesNot() throws Exception {
    // Given
    val first = live.student();
    val second = live.student();
    val third = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(first, roomId);
    val two = live.enter(second, roomId);
    val idle = live.enter(third, roomId);
    live.open(host, 1, one, two, idle);

    // When
    clock.advance(Duration.ofMillis(20_300));
    one.await("question.closing");
    answer(one, 1, "A");
    one.await("answer.accepted");
    assertFalse(one.transcript().contains("correctChoices"));
    clock.advance(Duration.ofMillis(300));
    val closed = one.await("question.closed");
    answer(two, 1, "A");

    // Then
    assertEquals(500, closed.path("you").path("earned").asInt());
    assertEquals("TOO_LATE", two.await("answer.refused").path("reason").asString());
    assertEquals(1, closed.path("answeredCount").asInt());
  }

  @Test
  void aTicketWorksOnceForItsRoomFromAListedOriginOnly() throws Exception {
    // Given
    val student = live.student();
    val exam = live.mixedExam();
    val roomId = live.createRoom(exam);

    // When / Then: the server answers with the protocol name only
    val ticket = live.ticket(student, roomId);
    val client = live.connect(roomId, ticket, LiveClient.ORIGIN);
    assertEquals("trellis.live.v1", client.subprotocol());
    client.await("room.snapshot");

    assertThrows(Exception.class, () -> live.connect(roomId, ticket, LiveClient.ORIGIN));
    val spare = live.ticket(student, roomId);
    assertThrows(Exception.class, () -> live.connect("999999", spare, LiveClient.ORIGIN));
    assertThrows(Exception.class, () -> live.connect(roomId, spare, "http://foreign.example.test"));
    assertThrows(Exception.class, () -> live.connect(roomId, spare, null));
    clock.advance(Duration.ofSeconds(31));
    assertThrows(Exception.class, () -> live.connect(roomId, spare, LiveClient.ORIGIN));
    assertFalse(client.isClosed());

    live.http()
        .json(live.http().post(live.outsider(), LIVE + "/" + roomId + "/tickets", null), 404);
    live.http()
        .json(live.http().post(live.anotherTeacher(), LIVE + "/" + roomId + "/tickets", null), 404);
    val anonymous =
        http.send(
            HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + LIVE + "/" + roomId + "/tickets"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build());
    assertEquals(401, anonymous.statusCode());
  }

  @Test
  void aSecondTabReplacesTheFirstAndComingBackKeepsTheAnswer() throws Exception {
    // Given
    val student = live.student();
    val other = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val tab = live.enter(student, roomId);
    val peer = live.enter(other, roomId);
    live.open(host, 1, tab, peer);
    answer(tab, 1, "A");
    tab.await("answer.accepted");

    // When
    val again = live.connect(roomId, live.ticket(student, roomId), LiveClient.ORIGIN);
    val snapshot = again.await("room.snapshot");

    // Then
    assertEquals(4001, tab.closeCode());
    assertEquals("OPEN", snapshot.path("phase").asString());
    assertEquals("A", snapshot.path("answered").path(0).asString());
    assertFalse(again.transcript().contains("correctChoices"));
  }

  @Test
  void aRemovedStudentAndOneWhoLeftTheClassAreLetGo() throws Exception {
    // Given
    val removed = live.student();
    val leaver = live.student();
    val stays = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(removed, roomId);
    val two = live.enter(leaver, roomId);
    val three = live.enter(stays, roomId);

    // When the teacher removes one, and another leaves the class
    host.send("host.remove_player", Map.of("playerId", removed.id().toString()));

    // Then
    assertEquals("BY_TEACHER", one.await("removed").path("reason").asString());
    assertEquals(4002, one.closeCode());
    live.http().json(live.http().post(removed, LIVE + "/" + roomId + "/tickets", null), 404);

    val left =
        http.request(
            port,
            "DELETE",
            RoundApi.CLASSES + "/" + live.classId + "/members/" + leaver.id(),
            live.teacher.token(),
            null);
    assertTrue(left.statusCode() < 300, left.body());
    live.open(host, 1, three);
    assertEquals("LEFT_CLASS", two.await("removed").path("reason").asString());
    assertEquals(4002, two.closeCode());
    assertFalse(two.transcript().contains("question.prepare"));
    answer(three, 1, "A");
    three.await("question.closed");
  }

  @Test
  void theRoomSeatsFiftyAndOnlyOneOfTwoGetsTheLastSeat() throws Exception {
    // Given 49 seats taken, by players who are not connected
    val first = live.student();
    val second = live.student();
    val third = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val id = Long.valueOf(roomId);
    new TransactionTemplate(transactions)
        .executeWithoutResult(
            status ->
                repository.seat(
                    id,
                    repository.findById(id).orElseThrow().epoch(),
                    LongStream.range(9_000_000, 9_000_049).boxed().toList(),
                    50,
                    clock.instant()));
    val ticketOne = live.ticket(first, roomId);
    val ticketTwo = live.ticket(second, roomId);

    // When two arrive for the last seat
    val one = live.connect(roomId, ticketOne, LiveClient.ORIGIN);
    val two = live.connect(roomId, ticketTwo, LiveClient.ORIGIN);
    Thread.sleep(1_000);

    // Then exactly one is seated and the other is told the room is full
    val refused = one.isClosed() ? one : two;
    val seated = refused == one ? two : one;
    assertTrue(refused.isClosed());
    assertFalse(seated.isClosed());
    assertEquals("LIVE_CHALLENGE_FULL", refused.await("error").path("code").asString());
    assertEquals(4002, refused.closeCode());
    seated.await("room.snapshot");
    assertEquals(
        50, repository.participantsOf(id).stream().filter(player -> !player.removed()).count());

    val full = live.http().post(third, LIVE + "/" + roomId + "/tickets", null);
    assertEquals("LIVE_CHALLENGE_FULL", live.http().json(full, 409).path("code").asString());
    live.ticket(refused == one ? second : first, roomId);
  }

  @Test
  void aRestartVoidsOnlyAnOpenQuestion() throws Exception {
    // Given an open question with a confirmed answer
    val student = live.student();
    val other = live.student();
    val roomId = live.createRoom(live.mixedExam());
    var host = live.enter(live.teacher, roomId);
    var player = live.enter(student, roomId);
    val idle = live.enter(other, roomId);
    live.open(host, 1, player, idle);
    answer(player, 1, "A");
    player.await("answer.accepted");

    // When
    rooms.stopAll();
    assertEquals(1012, player.closeCode());
    player = live.connect(roomId, live.ticket(student, roomId), LiveClient.ORIGIN);
    val voided = player.await("room.snapshot");

    // Then the question is void for everybody
    assertEquals("REVEAL", voided.path("phase").asString());
    assertTrue(voided.path("closed").path("voided").asBoolean());
    assertEquals(0, voided.path("you").path("points").asInt());

    // Given the next one closing, its answers already stored
    host = live.enter(live.teacher, roomId);
    live.open(host, 2, player);
    answer(player, 2, "A", "C");
    player.await("answer.accepted");
    player.await("question.closed");

    // Given the third one closing while someone has not answered
    val late = live.enter(other, roomId);
    live.open(host, 3, player, late);
    answer(player, 3, "true");
    player.await("answer.accepted");
    live.host(host, "host.close_question", "OPEN", 3);
    player.await("question.closing");

    // When
    rooms.stopAll();
    player = live.connect(roomId, live.ticket(student, roomId), LiveClient.ORIGIN);
    val scored = player.await("room.snapshot");

    // Then the stored answers are scored as usual
    assertEquals("REVEAL", scored.path("phase").asString());
    assertFalse(scored.path("closed").path("voided").asBoolean());
    assertEquals(2000, scored.path("you").path("points").asInt());
  }

  @Test
  void aHiddenBoardNeverNamesClassmatesToAPlayer() throws Exception {
    // Given
    val first = live.student();
    val second = live.student();
    val roomId = live.createRoom(live.request(live.mixedExam(), false, false));
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(first, roomId);
    val two = live.enter(second, roomId);

    // When
    live.open(host, 1, one, two);
    answer(one, 1, "A");
    answer(two, 1, "B");
    val closed = one.await("question.closed");

    // Then: own name only, own rank still given
    assertEquals(0, closed.path("leaderboard").size());
    assertEquals(1, closed.path("you").path("rank").asInt());
    assertFalse(one.transcript().contains("\"playerId\":\"" + second.id() + "\""));
  }

  @Test
  void creatingIsRefusedForABusyClassAndAnExamInUse() throws Exception {
    // Given
    live.student();
    val exam = live.mixedExam();
    val key = "create-" + exam;
    val request = live.request(exam, true, true);
    val first = live.http().json(live.http().postWithKey(live.teacher, LIVE, request, key), 201);

    // When / Then
    val replay = live.http().json(live.http().postWithKey(live.teacher, LIVE, request, key), 201);
    assertEquals(first.path("id"), replay.path("id"));
    assertEquals("LIVE_CHALLENGE_CLASS_BUSY", codeOf(request, 409));
    live.http()
        .json(
            live.http()
                .post(
                    live.teacher,
                    RoundApi.ROUNDS,
                    Map.of(
                        "questionSetId",
                        exam,
                        "settings",
                        RoundApi.settings("Exam", live.classId))),
            201);
    assertEquals("LIVE_CHALLENGE_EXAM_IN_USE", codeOf(request, 409));
    live.http().json(live.http().post(live.anotherTeacher(), LIVE, request), 404);
  }

  @Test
  void anAbandonedRoomDoesNotKeepItsClass() throws Exception {
    // Given
    live.student();
    val exam = live.mixedExam();
    val abandoned = live.createRoom(exam);

    // When
    clock.advance(Duration.ofMinutes(16));
    expire.execute(RequestContext.system("test", clock), rooms.held());

    // Then
    assertEquals(
        "CANCELLED", repository.findById(Long.valueOf(abandoned)).orElseThrow().phase().name());
    clock.advance(Duration.ofMinutes(-16));
    live.createRoom(exam);
  }

  @Test
  void aCancelledRoomIsStillReadByThoseWhoHadASeat() throws Exception {
    // Given a lobby with two seats, one of them taken away, and a classmate who never came
    val seated = live.student();
    val removed = live.student();
    val bystander = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(seated, roomId);
    val two = live.enter(removed, roomId);
    host.send("host.remove_player", Map.of("playerId", removed.id().toString()));
    two.await("removed");

    // When
    live.host(host, "host.finish", "LOBBY", 0);
    val cancelled = one.await("room.finished");

    // Then
    assertEquals("CANCELLED", cancelled.path("phase").asString());
    assertEquals(0, cancelled.path("you").path("points").asInt());
    assertEquals(1, cancelled.path("you").path("rank").asInt());
    val read = live.read(seated, MINE + "/" + roomId);
    assertEquals("CANCELLED", read.path("challenge").path("phase").asString());
    assertTrue(read.path("result").isNull() || read.path("result").isMissingNode());
    live.http().json(live.http().get(removed, MINE + "/" + roomId), 404);
    live.http().json(live.http().get(bystander, MINE + "/" + roomId), 404);
  }

  @Test
  void aRoomWhoseEndFailedToSaveIsStillEndedLater() throws Exception {
    // Given an open question, no teacher connected, and a database that refuses the end once
    val student = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(student, roomId);
    live.open(host, 1, one);
    jdbc.sql("CREATE SEQUENCE refused_end").update();
    jdbc.sql(
            "CREATE FUNCTION refuse_end() RETURNS trigger LANGUAGE plpgsql AS $$ BEGIN"
                + " IF nextval('refused_end') = 1 THEN RAISE EXCEPTION 'refused'; END IF;"
                + " RETURN NEW; END $$")
        .update();
    jdbc.sql(
            "CREATE TRIGGER refuse_end BEFORE UPDATE ON live_challenge FOR EACH ROW"
                + " WHEN (NEW.id = "
                + roomId
                + " AND NEW.phase = 'FINISHED') EXECUTE FUNCTION refuse_end()")
        .update();

    try {
      // When the room outlives its limit with the question still open, and time goes on
      host.close();
      clock.advance(Duration.ofHours(4));
      for (int tries = 0; tries < 100 && !"FINISHED".equals(phaseOf(roomId)); tries++) {
        Thread.sleep(100);
        clock.advance(Duration.ofSeconds(10));
      }

      // Then the refused end was tried again
      assertEquals("FINISHED", phaseOf(roomId));
      assertTrue(jdbc.sql("SELECT last_value FROM refused_end").query(Long.class).single() > 1);
    } finally {
      jdbc.sql("DROP TRIGGER refuse_end ON live_challenge").update();
      jdbc.sql("DROP FUNCTION refuse_end()").update();
      jdbc.sql("DROP SEQUENCE refused_end").update();
    }
  }

  private String phaseOf(final String roomId) {
    return repository.findById(Long.valueOf(roomId)).orElseThrow().phase().name();
  }

  @Test
  void finishingWhileTheNextQuestionIsPreparedStillTellsEachPlayerTheirPlace() throws Exception {
    // Given one question played, and the next being prepared
    val first = live.student();
    val second = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(first, roomId);
    val two = live.enter(second, roomId);
    live.open(host, 1, one, two);
    answer(one, 1, "A");
    answer(two, 1, "B");
    host.await("question.closed");
    live.host(host, "host.next", "REVEAL", 1);
    host.await("question.prepare");

    // When
    live.host(host, "host.finish", "PREPARE", 2);

    // Then
    val ahead = one.await("room.finished").path("you");
    val behind = two.await("room.finished").path("you");
    assertEquals(1000, ahead.path("points").asInt());
    assertEquals(1, ahead.path("rank").asInt());
    assertEquals(0, ahead.path("earned").asInt());
    assertEquals(0, ahead.path("choices").size());
    assertEquals(0, behind.path("points").asInt());
    assertEquals(2, behind.path("rank").asInt());
  }

  private String codeOf(final Map<String, Object> request, final int status) throws Exception {
    final JsonNode problem =
        live.http().json(live.http().post(live.teacher, LIVE, request), status);
    return problem.path("code").asString();
  }

  @Test
  void theRoomMovesOnByItselfAndFinishesAfterTheLastQuestion() throws Exception {
    // Given a room of three questions, with one player who answers
    val student = live.student();
    val other = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(student, roomId);
    val two = live.enter(other, roomId);
    live.open(host, 1, one, two);
    clock.advance(Duration.ofSeconds(4));
    answer(one, 1, "A");
    answer(two, 1, "B");

    // When the reveal has shown for its time
    val first = one.await("question.closed");
    assertEquals(clock.instant().plusSeconds(10), Instant.parse(first.path("nextAt").asString()));
    assertTrue(first.path("you").path("previousRank").isNull());
    clock.advance(Duration.ofSeconds(10));

    // Then the next question comes without the teacher, and the places before are told
    assertEquals(2, one.await("question.prepare").path("position").asInt());
    clock.advance(Duration.ofSeconds(3));
    one.await("question.open");
    two.await("question.open");
    answer(one, 2, "B");
    answer(two, 2, "A", "C");
    val second = one.await("question.closed", data -> data.path("position").asInt() == 2);
    assertEquals(2, second.path("you").path("rank").asInt());
    assertEquals(1, second.path("you").path("previousRank").asInt());
    assertEquals(1, second.path("leaderboard").path(0).path("rank").asInt());
    assertEquals(2, second.path("leaderboard").path(0).path("previousRank").asInt());

    // When the last reveal has shown as well
    clock.advance(Duration.ofSeconds(10));
    two.await("question.prepare", data -> data.path("position").asInt() == 3);
    clock.advance(Duration.ofSeconds(3));
    two.await("question.open", data -> data.path("position").asInt() == 3);
    answer(one, 3, "true");
    answer(two, 3, "true");
    val last = one.await("question.closed", data -> data.path("position").asInt() == 3);
    assertTrue(last.path("last").asBoolean());
    clock.advance(Duration.ofSeconds(10));

    // Then the game finishes by itself
    assertEquals("FINISHED", one.await("room.finished").path("phase").asString());
    assertEquals(4004, host.closeCode());
  }

  @Test
  void aPauseHoldsTheMoveAndAClickRacingTheTimerMovesOnce() throws Exception {
    // Given an open question in a paused game
    val student = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(student, roomId);
    live.open(host, 1, one);
    live.host(host, "host.pause", "OPEN", 1);
    assertTrue(one.await("room.paused").path("paused").asBoolean());

    // When the question closes and a long time passes
    answer(one, 1, "A");
    val closed = one.await("question.closed");
    assertTrue(closed.path("paused").asBoolean());
    assertTrue(closed.path("nextAt").isNull());
    clock.advance(Duration.ofSeconds(60));

    // Then nothing moved, and releasing gives the whole time again
    live.host(host, "host.resume", "REVEAL", 1);
    val resumed = one.await("room.paused");
    assertFalse(resumed.path("paused").asBoolean());
    assertEquals(clock.instant().plusSeconds(10), Instant.parse(resumed.path("nextAt").asString()));

    // When the time runs out as the teacher presses next
    host.await("question.closed");
    clock.advance(Duration.ofSeconds(10));
    live.host(host, "host.next", "REVEAL", 1);

    // Then the room moved one question only
    assertEquals(2, one.await("question.prepare").path("position").asInt());
    clock.advance(Duration.ofSeconds(3));
    assertEquals(2, one.await("question.open").path("position").asInt());
    assertFalse(one.transcript().contains("\"position\":3"), one.transcript());
  }

  @Test
  void theMoveIsHeldWhileNoTeacherIsThere() throws Exception {
    // Given a reveal
    val student = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(student, roomId);
    live.open(host, 1, one);
    answer(one, 1, "A");
    one.await("question.closed");

    // When the teacher leaves
    host.close();

    // Then the move is held
    assertTrue(one.await("room.paused").path("nextAt").isNull());
    clock.advance(Duration.ofSeconds(60));

    // When the teacher comes back
    val back = live.enter(live.teacher, roomId);

    // Then the whole time starts again, and the room moves on
    val released = one.await("room.paused");
    assertEquals(
        clock.instant().plusSeconds(10), Instant.parse(released.path("nextAt").asString()));
    clock.advance(Duration.ofSeconds(10));
    assertEquals(2, one.await("question.prepare").path("position").asInt());
    assertEquals(2, back.await("question.prepare").path("position").asInt());
  }

  @Test
  void theTeacherSeesWhoAnsweredAndTheWholeBoardEvenWhenPlayersSeeNone() throws Exception {
    // Given six players in a room that hides the board from them
    val students = new ArrayList<Person>();
    for (int i = 0; i < 6; i++) {
      students.add(live.student());
    }
    val roomId = live.createRoom(live.request(live.mixedExam(), false, false));
    val host = live.enter(live.teacher, roomId);
    val players = new ArrayList<LiveClient>();
    for (val student : students) {
      players.add(live.enter(student, roomId));
    }
    live.open(host, 1, players.toArray(LiveClient[]::new));

    // When one has answered
    answer(players.getFirst(), 1, "A");
    players.getFirst().await("answer.accepted");

    // Then only the teacher learns who
    clock.advance(Duration.ofSeconds(1));
    val progress = host.await("question.progress", data -> data.path("answeredCount").asInt() == 1);
    assertEquals(1, progress.path("answeredPlayerIds").size());
    val again = live.enter(live.teacher, roomId);
    assertTrue(again.transcript().contains("\"answeredPlayerIds\""), again.transcript());

    // When the question closes
    live.host(host, "host.close_question", "OPEN", 1);
    host.await("question.closing");
    clock.advance(Duration.ofSeconds(1));
    val forHost = host.await("question.closed");
    val forPlayer = players.getFirst().await("question.closed");

    // Then the teacher has every player with what they earned, and players have no board
    assertEquals(6, forHost.path("leaderboard").size());
    assertEquals(0, forHost.path("moreAtLastRank").asInt());
    assertEquals(1000, forHost.path("leaderboard").path(0).path("earned").asInt());
    assertEquals(0, forHost.path("leaderboard").path(1).path("earned").asInt());
    assertEquals(0, forPlayer.path("leaderboard").size());
    assertFalse(players.getFirst().transcript().contains("answeredPlayerIds"));

    // When the game is finished
    live.host(host, "host.finish", "REVEAL", 1);
    val finished = host.await("room.finished");

    // Then the final board is whole and adds nothing
    assertEquals(6, finished.path("leaderboard").size());
    assertEquals(0, finished.path("leaderboard").path(0).path("earned").asInt());
    assertEquals(0, players.getFirst().await("room.finished").path("leaderboard").size());
  }

  @Test
  void someoneArrivingAtTheRevealSeesTheQuestionAndTheSeatsEvenAfterARestart() throws Exception {
    // Given a revealed question
    val student = live.student();
    val other = live.student();
    val roomId = live.createRoom(live.mixedExam());
    var host = live.enter(live.teacher, roomId);
    val one = live.enter(student, roomId);
    live.open(host, 1, one);
    answer(one, 1, "A");
    assertEquals(1, one.await("question.closed").path("playerCount").asInt());

    // When a late joiner and, after a restart, the first player arrive
    val late = live.connect(roomId, live.ticket(other, roomId), LiveClient.ORIGIN);
    val seenLate = late.await("room.snapshot");
    rooms.stopAll();
    val back = live.connect(roomId, live.ticket(student, roomId), LiveClient.ORIGIN);
    val seenAfter = back.await("room.snapshot");

    // Then both are shown the question with its options, without a new key
    for (final JsonNode snapshot : List.of(seenLate, seenAfter)) {
      assertEquals("REVEAL", snapshot.path("phase").asString());
      assertEquals(2, snapshot.path("question").path("options").size());
      assertFalse(snapshot.path("question").path("prompt").isNull());
      assertEquals(2, snapshot.path("closed").path("playerCount").asInt());
    }
  }

  @Test
  void theListsSayHowManyPlayAndWhereTheStudentStands() throws Exception {
    // Given a finished game of two, one ahead of the other
    val first = live.student();
    val second = live.student();
    val bystander = live.student();
    val roomId = live.createRoom(live.mixedExam());
    val host = live.enter(live.teacher, roomId);
    val one = live.enter(first, roomId);
    val two = live.enter(second, roomId);
    val open = live.read(second, MINE).path("items").path(0);
    assertTrue(open.path("mine").path("rank").isNull());
    assertEquals(0, open.path("mine").path("points").asInt());
    val notSeated = live.read(bystander, MINE).path("items").path(0);
    assertTrue(notSeated.path("mine").isNull() || notSeated.path("mine").isMissingNode());
    assertEquals(2, notSeated.path("challenge").path("playerCount").asInt());
    live.open(host, 1, one, two);
    answer(one, 1, "A");
    answer(two, 1, "B");
    host.await("question.closed");

    // When the teacher finishes
    live.host(host, "host.finish", "REVEAL", 1);
    val ahead = one.await("room.finished").path("you");
    val behind = two.await("room.finished").path("you");
    assertEquals(1, ahead.path("rank").asInt());
    assertTrue(ahead.path("points").asInt() > 0);
    assertEquals(2, behind.path("rank").asInt());
    assertEquals(0, behind.path("points").asInt());

    // Then each list carries the seats and the teacher, and a student their place
    val mine = live.read(second, MINE).path("items").path(0);
    assertEquals(2, mine.path("mine").path("rank").asInt());
    assertEquals(0, mine.path("mine").path("points").asInt());
    val taught = live.read(live.teacher, LIVE).path("items").path(0);
    assertEquals(2, taught.path("playerCount").asInt());
    assertFalse(taught.path("teacherName").asString().isBlank());
    assertEquals(
        taught.path("teacherName").asString(),
        mine.path("challenge").path("teacherName").asString());
    assertEquals(0, live.read(bystander, MINE).path("items").size());
  }
}
