package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.singleChoice;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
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
import io.trellis.assessment.infrastructure.messaging.AttemptRetentionWorker;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/**
 * How long a guest's details are kept, and how a teacher removes them early. Rows are aged in the
 * database instead of moving the clock, which would also expire the teacher's sign-in.
 */
@SecurityTestContext
@RequiredArgsConstructor
class GuestRetentionTest {
  private static final String GUEST_LINKS = "/api/guest/exam-links/";
  private static final String KEY_HEADER = "X-Trellis-Guest-Key";
  private static final String NAME = "Quynh Anh";
  private static final String EMAIL = "quynh@example.test";
  private static final String GRADEBOOK = "/api/gradebook";
  private static final AtomicInteger ADDRESSES = new AtomicInteger();

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final AttemptRetentionWorker worker;
  private RoundApi api;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;
  private String address;

  @BeforeEach
  void aTeacherWithAnExam() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    val next = ADDRESSES.incrementAndGet();
    address = "10.214." + next / 250 + "." + (next % 250 + 1);
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    examId =
        api.json(
                api.post(
                    teacher, AssessmentApi.EXAMS, exam("Kept", written(1, singleChoice("one")))),
                201)
            .path("id")
            .asString();
  }

  @Test
  void detailsAreClearedTwelveMonthsAfterTheRoundClosesAndTheWorkStays() throws Exception {
    // Given: a guest with an alias who handed in, in a closed round.
    val round = assign(settings("Closed", classId));
    val code = linked(round);
    val guest = handedIn(code, NAME, EMAIL);
    api.json(
        api.put(
            teacher,
            path(round) + "/guests/" + guest.id() + "/alias",
            0,
            Map.of("alias", "Back row", "reason", "Why")),
        200);
    close(round);
    val address =
        "SELECT count(*) FROM exam_attempt_event WHERE attempt_id = :id"
            + " AND (client_address IS NOT NULL OR user_agent IS NOT NULL)";
    assertTrue(count(address, guest.attempt()) > 0);

    // When: one day short of twelve months.
    closedAt(round, yearAgo().plus(Duration.ofDays(1)));
    worker.purge();

    // Then
    assertEquals(NAME, row(round).path("name").asString());
    assertTrue(row(round).path("detailsClearedAt").isNull());
    assertEquals("SEATED", summary(code, guest.key()).path("viewer").asString());

    // When: one day past them.
    closedAt(round, yearAgo().minus(Duration.ofDays(1)));
    worker.purge();

    // Then: who they were is gone.
    assertCleared(guest.id());
    assertEquals(0, count(address, guest.attempt()));
    assertEquals(
        0,
        count(
            "SELECT count(*) FROM exam_round_participant WHERE guest_id = :id"
                + " AND alias IS NOT NULL",
            guest.id()));
    assertEquals("NEW", summary(code, guest.key()).path("viewer").asString());
    assertEquals(
        404,
        call("GET", GUEST_LINKS + code + "/attempts/" + guest.attempt(), guest.key(), null)
            .statusCode());
    assertEquals(
        404,
        call(
                "GET",
                GUEST_LINKS + code + "/attempts/" + guest.attempt() + "/result",
                guest.key(),
                null)
            .statusCode());

    // Then: every list still holds the seat, its paper and score.
    val seat = row(round);
    assertEquals("", seat.path("name").asString());
    assertTrue(seat.path("email").isNull());
    assertFalse(seat.path("detailsClearedAt").isNull());
    assertEquals(1, seat.path("score").asInt());
    assertEquals(0, listed(round, "q=quynh").size());
    assertEquals(0, listed(round, "q=back").size());
    val paper = api.json(api.get(teacher, "/api/exam-attempts/" + guest.attempt()), 200);
    assertEquals("", paper.path("name").asString());
    assertFalse(paper.path("detailsClearedAt").isNull());
    assertTrue(paper.path("networkAddress").isNull());
    assertTrue(paper.path("device").isNull());
    val rows = api.json(api.get(teacher, GRADEBOOK + "?roundId=" + id(round)), 200).path("items");
    assertEquals(2, rows.size());
    assertEquals(
        0,
        api.json(api.get(teacher, GRADEBOOK + "?q=quynh&roundId=" + id(round)), 200)
            .path("items")
            .size());
    val export =
        api.json(api.post(teacher, GRADEBOOK + "/exports", Map.of("roundId", id(round))), 200);
    assertEquals(2, export.path("rows").size());
    assertFalse(export.toString().contains(NAME));
    assertFalse(export.toString().contains(EMAIL));

    // When: the job runs again.
    val cleared = clearedAt(guest.id());
    worker.purge();

    // Then
    assertEquals(cleared, clearedAt(guest.id()));
  }

  @Test
  void aCancelledRoundCountsFromItsCancellation() throws Exception {
    // Given: a guest who never started, so only the age of the round keeps them.
    val round = assign(settings("Cancelled", classId));
    val code = linked(round);
    handedIn(code, "Other", null);
    val idle = guestId(create(code, NAME));
    jdbc.sql(
            "UPDATE exam_round SET state = 'CANCELLED', closed_at = NULL, updated_at = :at"
                + " WHERE id = :id")
        .param("at", Timestamp.from(yearAgo().plus(Duration.ofDays(1))))
        .param("id", id(round))
        .update();
    // Seen just now and made long ago, so that the sweep leaves the unstarted row to the retention.
    createdAt(round, yearAgo().minus(Duration.ofDays(30)));
    seenAt(idle, clock.instant());

    // When & Then
    worker.purge();
    assertEquals(2, uncleared(round));
    jdbc.sql("UPDATE exam_round SET updated_at = :at WHERE id = :id")
        .param("at", Timestamp.from(yearAgo().minus(Duration.ofDays(1))))
        .param("id", id(round))
        .update();
    worker.purge();
    assertEquals(0, uncleared(round));
  }

  @Test
  void aRoundThatNeverClosesCountsFromEachGuestsLastVisitAndSparesARunningAttempt()
      throws Exception {
    // Given: untimed, so a running attempt never ends by itself.
    val round =
        assign(with(with(settings("Endless", classId), "durationMinutes", null), "maxAttempts", 2));
    val code = linked(round);
    val gone = handedIn(code, NAME, EMAIL);
    val back = handedIn(code, "Came Back", null);
    val writing = started(code, "Still Writing");
    createdAt(round, yearAgo().minus(Duration.ofDays(30)));
    seenAt(gone.id(), yearAgo().plus(Duration.ofDays(1)));
    seenAt(back.id(), clock.instant().minus(Duration.ofDays(100)));
    seenAt(writing.id(), yearAgo().minus(Duration.ofDays(1)));

    // When & Then: one day short.
    worker.purge();
    assertEquals(3, uncleared(round));

    // When & Then: one day past.
    seenAt(gone.id(), yearAgo().minus(Duration.ofDays(1)));
    worker.purge();
    assertCleared(gone.id());
    assertEquals(2, uncleared(round));
    assertEquals(
        200,
        call("GET", GUEST_LINKS + code + "/attempts/" + writing.attempt(), writing.key(), null)
            .statusCode());
  }

  @Test
  void moreGuestsThanABatchAreClearedInOneRun() throws Exception {
    // Given
    val round = assign(settings("Crowd", classId));
    val code = linked(round);
    handedIn(code, NAME, null);
    close(round);
    closedAt(round, yearAgo().minus(Duration.ofDays(1)));
    fill(round, 1100, yearAgo().minus(Duration.ofDays(30)));
    // Each of them has started, so that the sweep leaves them to the retention.
    jdbc.sql(
            "INSERT INTO exam_round_participant"
                + " (round_id, guest_id, entry, created_at, started_at)"
                + " SELECT g.round_id, g.id, 'LINK', now(), now() FROM exam_round_guest g"
                + " WHERE g.round_id = :id ON CONFLICT DO NOTHING")
        .param("id", id(round))
        .update();

    // When
    worker.purge();

    // Then
    assertEquals(0, uncleared(round));
  }

  @Test
  void guestsWhoNeverStartedAreDeletedAfterADay() throws Exception {
    // Given
    val round = assign(settings("Swept", classId));
    val code = linked(round);
    val started = handedIn(code, NAME, null);
    val young = guestId(create(code, "Young"));
    val here = guestId(create(code, "Here"));
    val dayAgo = clock.instant().minus(Duration.ofDays(1));
    fill(round, 1100, dayAgo.minus(Duration.ofHours(1)));
    jdbc.sql("UPDATE exam_round_guest SET created_at = :at, last_seen_at = :at WHERE id = :id")
        .param("at", Timestamp.from(dayAgo.minus(Duration.ofMinutes(1))))
        .param("id", started.id())
        .update();
    jdbc.sql("UPDATE exam_round_guest SET created_at = :at, last_seen_at = :at WHERE id = :id")
        .param("at", Timestamp.from(dayAgo.plus(Duration.ofMinutes(1))))
        .param("id", young)
        .update();
    jdbc.sql("UPDATE exam_round_guest SET created_at = :at WHERE id = :id")
        .param("at", Timestamp.from(dayAgo.minus(Duration.ofDays(3))))
        .param("id", here)
        .update();

    // When
    worker.purge();
    worker.purge();

    // Then: the one who started, the young one and the one on the page remain.
    assertEquals(3, guestsOf(round));
    assertEquals(3, uncleared(round));
  }

  @Test
  void theOwnerRemovesOneGuestsDetailsEarlyAndOnce() throws Exception {
    // Given
    val round = assign(settings("Asked", classId));
    val code = linked(round);
    val guest = handedIn(code, NAME, EMAIL);
    val other = handedIn(code, "Other Guest", null);

    // When
    val answer = api.json(remove(teacher, round, guest.id()), 200);

    // Then
    assertEquals(1, answer.path("items").size());
    val seat = answer.path("items").path(0);
    assertEquals(guest.id().toString(), seat.path("guestId").asString());
    assertEquals("", seat.path("name").asString());
    assertFalse(seat.path("detailsClearedAt").isNull());
    assertEquals("HANDED_IN", seat.path("status").asString());
    assertCleared(guest.id());
    assertEquals("NEW", summary(code, guest.key()).path("viewer").asString());
    assertEquals(
        404, call("POST", GUEST_LINKS + code + "/attempts", guest.key(), null).statusCode());
    assertEquals("SEATED", summary(code, other.key()).path("viewer").asString());

    // When: asked again.
    val again = api.json(remove(teacher, round, guest.id()), 200);

    // Then: the same seat, and one line in the round's history, without the name.
    assertEquals(answer, again);
    assertEquals(
        1,
        count(
            "SELECT count(*) FROM exam_round_event"
                + " WHERE action = 'GUEST_DETAILS_CLEARED' AND guest_id = :id",
            guest.id()));
    val audits =
        jdbc.sql(
                "SELECT a::text FROM audit_event a WHERE action ="
                    + " 'exam-round.guest-details-removed' AND aggregate_id = :id")
            .param("id", round.path("id").asString())
            .query(String.class)
            .list();
    assertFalse(audits.isEmpty());
    assertFalse(audits.toString().contains(NAME));
    assertFalse(audits.toString().contains(EMAIL));
  }

  @Test
  void removingIsRefusedWhileTheAttemptRunsAndToAnyoneButTheOwner() throws Exception {
    // Given
    val round = assign(settings("Busy", classId));
    val code = linked(round);
    val writing = started(code, NAME);
    val unstarted = guestId(create(code, "Unstarted"));
    val elsewhere = assign(settings("Elsewhere", classId));
    val stranger = handedIn(linked(elsewhere), "Elsewhere", null);

    // When & Then
    val refused = api.json(remove(teacher, round, writing.id()), 409);
    assertEquals("EXAM_GUEST_ATTEMPT_RUNNING", refused.path("code").asString());
    assertEquals(NAME, row(round).path("name").asString());
    assertEquals(404, remove(api.teacher(), round, writing.id()).statusCode());
    assertEquals(403, remove(student, round, writing.id()).statusCode());
    assertEquals(
        401, call("DELETE", details(round, writing.id()), writing.key(), null).statusCode());
    assertEquals(404, remove(teacher, round, stranger.id()).statusCode());
    assertEquals(404, remove(teacher, round, unstarted).statusCode());
    assertEquals(404, remove(teacher, round, "abc").statusCode());
    assertEquals(2, uncleared(round));
    assertEquals(1, uncleared(elsewhere));

    // When: the paper's time has run out, before anything has stored that.
    jdbc.sql("UPDATE exam_attempt SET deadline_at = :at WHERE id = :id")
        .param("at", Timestamp.from(clock.instant().minus(Duration.ofMinutes(1))))
        .param("id", writing.attempt())
        .update();

    // Then
    api.json(remove(teacher, round, writing.id()), 200);
    assertCleared(writing.id());
  }

  @Test
  void aClearedGuestTakesNoAliasAgain() throws Exception {
    // Given
    val round = assign(settings("Unnamed", classId));
    val code = linked(round);
    val guest = handedIn(code, NAME, null);
    val kept = handedIn(code, "Other Guest", null);
    api.json(remove(teacher, round, guest.id()), 200);

    // When & Then: neither a new alias nor taking it away.
    for (val wanted : List.of("Back row", "")) {
      val refused = api.json(alias(teacher, round, guest.id(), wanted), 409);
      assertEquals("EXAM_GUEST_DETAILS_CLEARED", refused.path("code").asString());
    }
    assertEquals(
        0,
        count(
            "SELECT count(*) FROM exam_round_participant WHERE guest_id = :id"
                + " AND alias IS NOT NULL",
            guest.id()));
    assertEquals(404, alias(api.teacher(), round, guest.id(), "Back row").statusCode());
    api.json(alias(teacher, round, kept.id(), "Back row"), 200);
  }

  // --- the guest's side

  private record Sat(Long id, String key, Long attempt) {}

  private String create(final String code, final String name) throws Exception {
    return api.json(create(code, name, null), 201).path("key").asString();
  }

  private HttpResponse<String> create(final String code, final String name, final String email)
      throws Exception {
    val body = new HashMap<String, Object>();
    body.put("name", name);
    body.put("email", email);
    return call("POST", GUEST_LINKS + code + "/guests", null, body);
  }

  /** The newest guest's id; the key is only checked to exist. */
  private Long guestId(final String key) {
    assertFalse(key.isEmpty());
    return jdbc.sql("SELECT max(id) FROM exam_round_guest").query(Long.class).single();
  }

  private Sat started(final String code, final String name) throws Exception {
    return started(code, name, null);
  }

  private Sat started(final String code, final String name, final String email) throws Exception {
    val key = api.json(create(code, name, email), 201).path("key").asString();
    val guest = guestId(key);
    val attempt =
        api.json(call("POST", GUEST_LINKS + code + "/attempts", key, null), 200)
            .path("id")
            .asLong();
    return new Sat(guest, key, attempt);
  }

  private Sat handedIn(final String code, final String name, final String email) throws Exception {
    val sat = started(code, name, email);
    val at = GUEST_LINKS + code + "/attempts/" + sat.attempt();
    val paper = api.json(call("GET", at, sat.key(), null), 200);
    val question =
        paper.path("sections").path(0).path("questions").path(0).path("questionRevisionId");
    api.json(
        call(
            "PUT",
            at + "/answers",
            sat.key(),
            List.of(AttemptApi.answer(question.asString(), Map.of("optionIds", List.of("A")), 0))),
        200);
    api.json(call("POST", at + "/hand-in", sat.key(), null), 200);
    return sat;
  }

  private JsonNode summary(final String code, final String key) throws Exception {
    return api.json(call("GET", GUEST_LINKS + code, key, null), 200);
  }

  private HttpResponse<String> call(
      final String method, final String at, final String key, final Object body) throws Exception {
    val headers = new HashMap<String, String>();
    headers.put("X-Forwarded-For", address);
    if (key != null) {
      headers.put(KEY_HEADER, key);
    }
    return http.request(port, method, at, null, body, headers);
  }

  // --- the teacher's side and the rows

  private JsonNode assign(final Map<String, Object> wanted) throws Exception {
    return api.json(
        api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", wanted)), 201);
  }

  private String linked(final JsonNode round) throws Exception {
    return api.json(api.put(teacher, path(round) + "/link", 0, Map.of("enabled", true)), 200)
        .path("code")
        .asString();
  }

  private void close(final JsonNode round) throws Exception {
    val current = api.json(api.get(teacher, path(round)), 200);
    api.json(
        api.command(
            teacher,
            path(round) + "/close",
            current.path("version").asLong(),
            Map.of("reason", "Done")),
        200);
  }

  private HttpResponse<String> alias(
      final Person person, final JsonNode round, final Long guestId, final String wanted)
      throws Exception {
    return api.put(
        person,
        path(round) + "/guests/" + guestId + "/alias",
        0,
        Map.of("alias", wanted, "reason", "Why"));
  }

  private static String details(final JsonNode round, final Object guestId) {
    return path(round) + "/guests/" + guestId + "/details";
  }

  private HttpResponse<String> remove(
      final Person person, final JsonNode round, final Object guestId) throws Exception {
    return http.request(port, "DELETE", details(round, guestId), person.token(), null, Map.of());
  }

  private List<JsonNode> listed(final JsonNode round, final String query) throws Exception {
    return api.json(api.get(teacher, path(round) + "/participants?" + query), 200)
        .path("items")
        .valueStream()
        .toList();
  }

  /** The guest's line among the participants. */
  private JsonNode row(final JsonNode round) throws Exception {
    return listed(round, "entry=LINK").getFirst();
  }

  private Instant yearAgo() {
    return clock.instant().atOffset(ZoneOffset.UTC).minusMonths(12).toInstant();
  }

  private void closedAt(final JsonNode round, final Instant at) {
    jdbc.sql("UPDATE exam_round SET closed_at = :at WHERE id = :id")
        .param("at", Timestamp.from(at))
        .param("id", id(round))
        .update();
    createdAt(round, at.minus(Duration.ofDays(1)));
  }

  private void createdAt(final JsonNode round, final Instant at) {
    jdbc.sql("UPDATE exam_round_guest SET created_at = :at WHERE round_id = :id")
        .param("at", Timestamp.from(at))
        .param("id", id(round))
        .update();
  }

  private void seenAt(final Long guestId, final Instant at) {
    jdbc.sql("UPDATE exam_round_guest SET last_seen_at = :at WHERE id = :id")
        .param("at", Timestamp.from(at))
        .param("id", guestId)
        .update();
  }

  /** Guests who only typed a name, written straight to the table. */
  private void fill(final JsonNode round, final int count, final Instant at) {
    jdbc.sql(
            "INSERT INTO exam_round_guest"
                + " (round_id, link_id, created_at, last_seen_at, name, token_hash)"
                + " SELECT l.round_id, l.id, :at, :at, 'Filler',"
                + " md5(random()::text) || md5(random()::text)"
                + " FROM exam_round_link l, generate_series(1, :count)"
                + " WHERE l.round_id = :round AND l.retired_at IS NULL")
        .param("at", Timestamp.from(at))
        .param("count", count)
        .param("round", id(round))
        .update();
  }

  private void assertCleared(final Long guestId) {
    assertEquals(
        1,
        count(
            "SELECT count(*) FROM exam_round_guest WHERE id = :id AND cleared_at IS NOT NULL"
                + " AND name IS NULL AND email IS NULL AND token_hash IS NULL",
            guestId));
  }

  private Timestamp clearedAt(final Long guestId) {
    return jdbc.sql("SELECT cleared_at FROM exam_round_guest WHERE id = :id")
        .param("id", guestId)
        .query(Timestamp.class)
        .single();
  }

  private int uncleared(final JsonNode round) {
    return count(
        "SELECT count(*) FROM exam_round_guest WHERE round_id = :id AND cleared_at IS NULL",
        id(round));
  }

  private int guestsOf(final JsonNode round) {
    return count("SELECT count(*) FROM exam_round_guest WHERE round_id = :id", id(round));
  }

  private int count(final String sql, final Long id) {
    return jdbc.sql(sql).param("id", id).query(Integer.class).single();
  }

  private static Long id(final JsonNode round) {
    return Long.valueOf(round.path("id").asString());
  }
}
