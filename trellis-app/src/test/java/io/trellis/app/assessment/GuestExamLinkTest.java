package io.trellis.app.assessment;

import static io.trellis.app.assessment.AssessmentApi.entry;
import static io.trellis.app.assessment.AssessmentApi.exam;
import static io.trellis.app.assessment.AssessmentApi.question;
import static io.trellis.app.assessment.AssessmentApi.written;
import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.config.FeatureFlags;
import io.trellis.app.media.MediaApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import io.trellis.platform.media.application.model.MediaStatus;
import io.trellis.platform.media.infrastructure.persistence.MediaEntity;
import io.trellis.platform.media.infrastructure.persistence.MediaJpaRepository;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** People without an account who take a round through its link. */
@SecurityTestContext
@RequiredArgsConstructor
class GuestExamLinkTest {
  private static final String GUEST_LINKS = "/api/guest/exam-links/";
  private static final String KEY_HEADER = "X-Trellis-Guest-Key";
  private static final String EXPLANATION = "WHY-IT-IS-SO";
  private static final String UNKNOWN_CODE = "ZZZZZZ";
  private static final AtomicInteger ADDRESSES = new AtomicInteger();

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private final JdbcClient jdbc;
  private final MediaJpaRepository media;
  private final FeatureFlags flags;
  private RoundApi api;
  private Person teacher;
  private Person student;
  private String classId;
  private String examId;
  private String promptPicture;
  private String choicePicture;
  private String explanationPicture;
  private String address;

  @BeforeEach
  void anExamWithPicturesAndAnAddressOfItsOwn() throws Exception {
    api = new RoundApi(http, identities, port);
    clock.freeze();
    address = newAddress();
    teacher = api.teacher();
    student = api.student();
    classId = api.createClass(teacher, "Alpha");
    api.join(teacher, classId, student);
    promptPicture = picture();
    choicePicture = picture();
    explanationPicture = picture();
    val single =
        new HashMap<>(
            question(
                "SINGLE_CHOICE",
                "Look " + tag(promptPicture),
                Map.of("options", List.of(entry("A", tag(choicePicture)), entry("B", "Hue"))),
                Map.of("correctOptionIds", List.of("A"))));
    single.put("explanation", EXPLANATION + tag(explanationPicture));
    examId =
        api.json(api.post(teacher, AssessmentApi.EXAMS, exam("Guests", written(1, single))), 201)
            .path("id")
            .asString();
  }

  @Test
  void aGuestTakesARoundAndReadsOnlyWhatIsReleased() throws Exception {
    // Given
    val round = assign("Open day", 1);
    val code = linked(round);

    // When & Then: the summary of a new person, then of the named guest.
    val before = json(summary(code, null), 200);
    assertEquals("NEW", before.path("viewer").asString());
    assertEquals("OPEN", before.path("state").asString());
    assertTrue(before.path("roundId").isNull());
    assertTrue(before.path("assignment").isNull());
    assertFalse(before.has("guestName"));
    val created = create(code, "  Mai Tran ", " Mai@Example.TEST ");
    assertEquals("no-cache, no-store, max-age=0, must-revalidate", cacheControl(created));
    val key = json(created, 201).path("key").asString();
    assertEquals(43, key.length());
    val named = json(summary(code, key), 200);
    assertEquals("SEATED", named.path("viewer").asString());
    assertEquals("Mai Tran", named.path("guestName").asString());
    assertTrue(named.path("assignment").path("canStart").asBoolean());
    assertEquals(0, seats(round));
    assertEquals(
        "mai@example.test",
        jdbc.sql("SELECT email FROM exam_round_guest WHERE round_id = :id")
            .param("id", id(round))
            .query(String.class)
            .single());

    // When & Then: the paper holds no key and no explanation, and only its own pictures open.
    val paperResponse = start(code, key);
    val paper = json(paperResponse, 200);
    assertSecretsAbsent(paperResponse.body());
    assertEquals(
        "LINK",
        jdbc.sql("SELECT entry FROM exam_round_participant WHERE round_id = :id")
            .param("id", id(round))
            .query(String.class)
            .single());
    val attempt = paper.path("id").asString();
    for (val picture : List.of(promptPicture, choicePicture)) {
      val link = json(picture(code, key, attempt, picture), 200);
      assertTrue(link.path("url").asString().startsWith("http"));
      assertTrue(link.path("expiresAt").isString());
    }
    assertNotFound(picture(code, key, attempt, explanationPicture));
    assertNotFound(picture(code, key, attempt, picture()));
    assertNotFound(picture(code, key, attempt, "not-an-id"));

    // When & Then: save, leave, come back to the same paper and hand in.
    val answer = right(paper);
    val saved = json(save(code, key, attempt, answer), 200);
    assertFalse(saved.path("answers").path(0).path("conflict").asBoolean(), saved.toString());
    assertEquals(1, json(leave(code, key, attempt), 200).path("leaveCount").asInt());
    assertEquals(attempt, json(start(code, key), 200).path("id").asString());
    assertEquals(1, json(read(code, key, attempt), 200).path("answers").size());
    assertEquals(
        attempt,
        json(summary(code, key), 200).path("assignment").path("runningAttemptId").asString());
    assertCode(404, "ATTEMPT_NOT_FOUND", result(code, key, attempt));
    val receipt = handIn(code, key, attempt);
    assertEquals(1, json(receipt, 200).path("answeredCount").asInt());
    assertSecretsAbsent(receipt.body());

    // When & Then: nothing of the result before release.
    val waiting = result(code, key, attempt);
    assertEquals("WAITING", json(waiting, 200).path("status").asString());
    assertFalse(json(waiting, 200).has("score"));
    assertFalse(json(waiting, 200).has("sections"));
    assertSecretsAbsent(waiting.body());
    val line = json(summary(code, key), 200).path("assignment");
    assertEquals("WAITING", line.path("resultStatus").asString());
    assertFalse(line.has("score"));
    assertNotFound(picture(code, key, attempt, explanationPicture));

    // When & Then: released once the round closes, also with the link off.
    switched(round, false);
    close(round);
    val released = json(result(code, key, attempt), 200);
    assertEquals("RELEASED", released.path("status").asString());
    assertEquals("1.00", released.path("score").decimalValue().setScale(2).toPlainString());
    assertTrue(released.toString().contains(EXPLANATION));
    val after = json(summary(code, key), 200);
    assertEquals("CLOSED", after.path("state").asString());
    assertEquals("RELEASED", after.path("assignment").path("resultStatus").asString());
    assertNotFound(summary(code, null));
  }

  @Test
  void everyRouteOpensOnlyToTheGuestItIsFor() throws Exception {
    // Given: guest A with a paper, guest B of the same round and a guest of another round.
    val round = assign("Open day", 2);
    val code = linked(round);
    val a = guest(code, "A");
    val b = guest(code, "B");
    val other = linked(assign("Elsewhere", 1));
    val c = guest(other, "C");
    val attempt = json(start(code, a), 200).path("id").asString();
    json(start(code, b), 200);

    // When & Then: a new person reads the open link, whatever they send as a key.
    for (val key : new String[] {null, "wrong", c}) {
      val summary = json(summary(code, key), 200);
      assertEquals("NEW", summary.path("viewer").asString());
      assertTrue(summary.path("assignment").isNull());
    }
    assertEquals("SEATED", json(summary(code, b), 200).path("viewer").asString());
    // A bearer token gives nothing here.
    assertEquals(
        "NEW",
        json(call("GET", GUEST_LINKS + code, student.token(), null, null, address), 200)
            .path("viewer")
            .asString());

    // When & Then: every refusal is the same answer.
    val refusals = new ArrayList<String>();
    for (val key : new String[] {b, c, null, "wrong"}) {
      for (val response :
          List.of(
              read(code, key, attempt),
              save(code, key, attempt, Map.of()),
              handIn(code, key, attempt),
              leave(code, key, attempt),
              result(code, key, attempt),
              picture(code, key, attempt, promptPicture))) {
        refusals.add(problem(response));
      }
    }
    for (val key : new String[] {c, null, "wrong"}) {
      refusals.add(problem(start(code, key)));
    }
    val path = GUEST_LINKS + code + "/attempts/" + attempt;
    for (val response :
        List.of(
            call("GET", path, student.token(), null, null, address),
            call("GET", path + "/result", student.token(), null, null, address),
            call("POST", path + "/hand-in", student.token(), null, null, address),
            call("POST", GUEST_LINKS + code + "/attempts", student.token(), null, null, address),
            call("GET", path + "/pictures/" + promptPicture, teacher.token(), null, null, address),
            start(UNKNOWN_CODE, a),
            summary(UNKNOWN_CODE, a),
            create(UNKNOWN_CODE, "D", null))) {
      refusals.add(problem(response));
    }
    switched(round, false);
    for (val key : new String[] {c, null, "wrong"}) {
      refusals.add(problem(summary(code, key)));
    }
    refusals.add(problem(create(code, "D", null)));
    assertEquals(1, Set.copyOf(refusals).size(), refusals.toString());
    assertTrue(refusals.getFirst().startsWith("404|EXAM_LINK_NOT_FOUND|"), refusals.getFirst());

    // And the paper is untouched.
    assertEquals("RUNNING", json(read(code, a, attempt), 200).path("state").asString());
  }

  @Test
  void withTheFeatureOffNoGuestRouteExists() throws Exception {
    val code = linked(assign("Open day", 1));
    val key = guest(code, "A");
    val attempt = json(start(code, key), 200).path("id").asString();
    doReturn(false).when(flags).isEnabled(FeatureFlags.GUEST_EXAM_LINKS);

    for (val response :
        List.of(
            summary(code, key),
            create(code, "B", null),
            start(code, key),
            read(code, key, attempt),
            save(code, key, attempt, Map.of()),
            handIn(code, key, attempt),
            leave(code, key, attempt),
            result(code, key, attempt),
            picture(code, key, attempt, promptPicture))) {
      assertCode(404, "FEATURE_DISABLED", response);
    }
  }

  @Test
  void parallelStartsOfOneGuestLeaveOneAttempt() throws Exception {
    val round = assign("Race", 3);
    val code = linked(round);
    val key = guest(code, "A");

    val ids =
        race(8, () -> start(code, key)).stream()
            .map(response -> json(response, 200).path("id").asString())
            .distinct()
            .toList();

    assertEquals(1, ids.size());
    assertEquals(1, seats(round));
  }

  @Test
  void theLinkDecidesWhoMayStillStart() throws Exception {
    // Given: one guest has started, one is only named.
    val round = assign("Open day", 3);
    val code = linked(round);
    val started = guest(code, "A");
    val named = guest(code, "B");
    val attempt = json(start(code, started), 200).path("id").asString();

    // When the link goes off, the named guest is a new person; the started one carries on.
    switched(round, false);
    assertNotFound(start(code, named));
    assertNotFound(summary(code, named));
    assertEquals(1, seats(round));
    assertEquals(attempt, json(start(code, started), 200).path("id").asString());
    json(handIn(code, started, attempt), 200);
    assertCode(409, "ATTEMPT_LINK_CLOSED", start(code, started));
    assertFalse(json(summary(code, started), 200).path("assignment").path("canStart").asBoolean());

    // When the code is replaced, the started guest uses the rest through the old one.
    switched(round, true);
    val next = json(api.post(teacher, path(round) + "/link/replacement", null), 200);
    val newCode = next.path("code").asString();
    assertNotFound(start(code, named));
    assertNotFound(create(code, "C", null));
    val second = json(start(code, started), 200);
    assertEquals(2, second.path("number").asInt());
    assertEquals("NEW", json(summary(newCode, started), 200).path("viewer").asString());
    assertNotFound(start(newCode, started));
    assertNotFound(read(newCode, started, second.path("id").asString()));

    // When the new code is off too, nothing new starts anywhere.
    json(handIn(code, started, second.path("id").asString()), 200);
    switched(round, false);
    assertCode(409, "ATTEMPT_LINK_CLOSED", start(code, started));
  }

  @Test
  void aRoundThatClosesDuringWorkKeepsTheGraceForGuests() throws Exception {
    // Given: a round that closes in ten minutes.
    val settings =
        with(
            with(releasing(settings("Short", classId)), "opensAt", clock.instant().toString()),
            "closesAt",
            clock.instant().plus(Duration.ofMinutes(10)).toString());
    val round =
        api.json(
            api.post(teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings)), 201);
    val code = linked(round);
    val key = guest(code, "A");
    val late = guest(code, "B");
    val paper = json(start(code, key), 200);
    val attempt = paper.path("id").asString();

    clock.advance(Duration.ofMinutes(10).plusSeconds(20));
    json(save(code, key, attempt, right(paper)), 200);
    assertCode(409, "EXAM_ROUND_STATE", start(code, late));
    assertCode(409, "EXAM_ROUND_STATE", create(code, "C", null));

    clock.advance(Duration.ofSeconds(11));
    assertCode(409, "ATTEMPT_OVER", save(code, key, attempt, right(paper)));
    assertEquals("CLOCK", json(handIn(code, key, attempt), 200).path("kind").asString());
    assertEquals("RELEASED", json(result(code, key, attempt), 200).path("status").asString());
  }

  @Test
  void aRestrictedOrVoidedGuestIsStopped() throws Exception {
    val round = assign("Open day", 2);
    val code = linked(round);
    val restricted = guest(code, "A");
    val voided = guest(code, "B");
    val first = json(start(code, restricted), 200);
    val second = json(start(code, voided), 200);
    val firstId = first.path("id").asString();
    val secondId = second.path("id").asString();
    // The teacher's commands take guests only later; the columns are what they will set.
    mark("restricted_at", firstId);
    mark("invalidated_at", secondId);

    for (val entry : Map.of(restricted, firstId, voided, secondId).entrySet()) {
      val key = entry.getKey();
      val attempt = entry.getValue();
      assertCode(409, "ATTEMPT_BLOCKED", save(code, key, attempt, right(first)));
      assertCode(409, "ATTEMPT_BLOCKED", handIn(code, key, attempt));
      assertCode(409, "ATTEMPT_NOT_ALLOWED", start(code, key));
      assertTrue(json(summary(code, key), 200).path("assignment").path("restricted").asBoolean());
    }
  }

  @Test
  void aNameAndAnEmailFollowTheirRules() throws Exception {
    val code = linked(assign("Open day", 1));

    for (val name : new String[] {null, "", "   ", "a".repeat(81), "A\nB", "A\tB", "A\u2028B"}) {
      val refused = json(create(code, name, null), 422);
      assertEquals("EXAM_GUEST_INVALID", refused.path("code").asString());
      assertEquals("name", refused.path("errors").path(0).path("field").asString());
    }
    for (val email :
        new String[] {
          "mai",
          "mai@",
          "mai@example",
          "a b@example.test",
          "@example.test",
          "a".repeat(250) + "@example.test"
        }) {
      val refused = json(create(code, "Mai", email), 422);
      assertEquals("email", refused.path("errors").path(0).path("field").asString(), email);
    }
    json(create(code, "a".repeat(80), "   "), 201);
    json(create(code, "Đỗ Thị Hạnh", "a".repeat(241) + "@example.test"), 201);
  }

  @Test
  void aRoundTakesFiveHundredGuestsAlsoWhenTheyStartTogether() throws Exception {
    // Given: 498 guests who started, and one more who is restricted.
    val round = assign("Full", 1);
    val code = linked(round);
    fill(round, 498, null);
    fill(round, 1, "restricted");
    val keys = new ArrayList<String>();
    for (int i = 0; i < 6; i++) {
      keys.add(guest(code, "G" + i));
    }

    // When: six first starts at once.
    val next = new AtomicInteger();
    val answers = race(6, () -> start(code, keys.get(next.getAndIncrement())));

    // Then
    assertEquals(2, answers.stream().filter(response -> response.statusCode() == 200).count());
    for (val response : answers) {
      if (response.statusCode() != 200) {
        assertCode(409, "EXAM_GUEST_LIMIT_REACHED", response);
      }
    }
    // Those two carry on in the full round, and the other four still find no place.
    int running = 0;
    for (val key : keys) {
      val again = start(code, key);
      if (again.statusCode() == 200) {
        running++;
      } else {
        assertCode(409, "EXAM_GUEST_LIMIT_REACHED", again);
      }
    }
    assertEquals(2, running);
  }

  @Test
  void aClassBehindOneAddressStartsAndAutosavesWithoutBeingLimited() throws Exception {
    val round = assign("Class", 1);
    val code = linked(round);
    val keys = new ArrayList<String>();
    val papers = new ArrayList<JsonNode>();
    for (int i = 0; i < 50; i++) {
      json(summary(code, null), 200);
      keys.add(guest(code, "Pupil " + i));
      json(summary(code, keys.get(i)), 200);
      papers.add(json(start(code, keys.get(i)), 200));
    }

    // Each saves several times, far more than one guest's share of a single bucket.
    for (int save = 0; save < 3; save++) {
      for (int i = 0; i < 50; i++) {
        json(
            save(
                code,
                keys.get(i),
                papers.get(i).path("id").asString(),
                AttemptApi.answer(
                    questionId(papers.get(i)), Map.of("optionIds", List.of("A")), save)),
            200);
      }
    }
    assertEquals(50, seats(round));

    // The whole class hands in, which also leaves no running paper behind for later tests.
    for (int i = 0; i < 50; i++) {
      json(handIn(code, keys.get(i), papers.get(i).path("id").asString()), 200);
    }
  }

  @Test
  void anAddressIsLimitedInLookupsAndNewGuestsAndAGuestInWrites() throws Exception {
    val round = assign("Limits", 1);
    val code = linked(round);
    val key = guest(code, "A");
    val attempt = json(start(code, key), 200).path("id").asString();

    // Lookups: 120 a minute, the signed-in route counting with the guest one.
    address = newAddress();
    int allowed = 0;
    HttpResponse<String> answer =
        call("GET", "/api/me/exam-links/" + code, student.token(), null, null, address);
    while (answer.statusCode() != 429 && allowed < 400) {
      allowed++;
      answer = summary(code, null);
    }
    assertLimited(answer);
    assertTrue(allowed >= 120, "allowed " + allowed);

    // New guests: 60 a minute.
    int created = 0;
    answer = create(code, "B", null);
    while (answer.statusCode() == 201 && created < 200) {
      created++;
      answer = create(code, "B", null);
    }
    assertLimited(answer);
    assertTrue(created >= 60, "created " + created);

    // Attempt writes: 120 a minute for one guest, from whatever address.
    int written = 0;
    answer = leave(code, key, attempt);
    while (answer.statusCode() == 200 && written < 400) {
      written++;
      address = newAddress();
      answer = leave(code, key, attempt);
    }
    assertLimited(answer);
    assertTrue(written >= 119, "written " + written);
  }

  @Test
  void theKeyAndTheNameStayOutOfEverythingThatIsKept() throws Exception {
    val rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    val logs = new ListAppender<ILoggingEvent>();
    logs.start();
    rootLogger.addAppender(logs);
    try {
      // Given: an essay, so the teacher is told about a paper waiting to be marked.
      val essayExam =
          api.json(
                  api.post(
                      teacher,
                      AssessmentApi.EXAMS,
                      with(
                          exam("Essay", written(1, AssessmentApi.essay("Write"))),
                          "essayRubricLabel",
                          "Rubric")),
                  201)
              .path("id")
              .asString();
      val round =
          api.json(
              api.post(
                  teacher,
                  ROUNDS,
                  Map.of("questionSetId", essayExam, "settings", settings("Essay day", classId))),
              201);
      val code = linked(round);
      val name = "Zyxwv Quoll";
      val email = "zyxwv.quoll@example.test";

      // When
      val key = json(create(code, name, email), 201).path("key").asString();
      val attempt = json(start(code, key), 200).path("id").asString();
      json(summary(code, key), 200);
      json(leave(code, key, attempt), 200);
      json(handIn(code, key, attempt), 200);
      json(result(code, key, attempt), 200);
      create(code, name + "\n", email);
      read(code, key + "x", attempt);

      // Then
      val secrets = List.of(key, name, email);
      val tables =
          jdbc.sql(
                  "SELECT table_name FROM information_schema.tables WHERE table_schema ="
                      + " current_schema() AND table_type = 'BASE TABLE'"
                      + " AND table_name <> 'exam_round_guest'")
              .query(String.class)
              .list();
      assertTrue(
          tables.containsAll(List.of("audit_event", "outbox_event", "idempotency_record")),
          tables.toString());
      for (val table : tables) {
        for (val secret : secrets) {
          assertEquals(
              0,
              jdbc.sql(
                      "SELECT count(*) FROM "
                          + table
                          + " t WHERE strpos(CAST(t.* AS text), :s) > 0")
                  .param("s", secret)
                  .query(Integer.class)
                  .single(),
              table);
        }
      }
      assertNotEquals(
          0,
          jdbc.sql("SELECT count(*) FROM outbox_event WHERE strpos(CAST(payload AS text), :s) > 0")
              .param("s", "Essay day")
              .query(Integer.class)
              .single());
      val rendered =
          logs.list.stream()
              .map(
                  event ->
                      event.getFormattedMessage() + " " + String.valueOf(event.getKeyValuePairs()))
              .toList();
      assertTrue(
          rendered.stream()
              .noneMatch(line -> secrets.stream().anyMatch(secret -> line.contains(secret))));
    } finally {
      rootLogger.detachAppender(logs);
    }
  }

  // --- the guest's calls

  private HttpResponse<String> call(
      final String method,
      final String at,
      final String bearer,
      final String key,
      final Object body,
      final String from)
      throws Exception {
    val headers = new HashMap<String, String>();
    headers.put("X-Forwarded-For", from);
    if (key != null) {
      headers.put(KEY_HEADER, key);
    }
    return http.request(port, method, at, bearer, body, headers);
  }

  private HttpResponse<String> summary(final String code, final String key) throws Exception {
    return call("GET", GUEST_LINKS + code, null, key, null, address);
  }

  private HttpResponse<String> create(final String code, final String name, final String email)
      throws Exception {
    val body = new HashMap<String, Object>();
    body.put("name", name);
    body.put("email", email);
    return call("POST", GUEST_LINKS + code + "/guests", null, null, body, address);
  }

  private String guest(final String code, final String name) throws Exception {
    return json(create(code, name, null), 201).path("key").asString();
  }

  private HttpResponse<String> start(final String code, final String key) throws Exception {
    return call("POST", GUEST_LINKS + code + "/attempts", null, key, null, address);
  }

  private static String attemptPath(final String code, final String attempt) {
    return GUEST_LINKS + code + "/attempts/" + attempt;
  }

  private HttpResponse<String> read(final String code, final String key, final String attempt)
      throws Exception {
    return call("GET", attemptPath(code, attempt), null, key, null, address);
  }

  private HttpResponse<String> save(
      final String code, final String key, final String attempt, final Object answer)
      throws Exception {
    return call(
        "PUT", attemptPath(code, attempt) + "/answers", null, key, List.of(answer), address);
  }

  private HttpResponse<String> handIn(final String code, final String key, final String attempt)
      throws Exception {
    return call("POST", attemptPath(code, attempt) + "/hand-in", null, key, null, address);
  }

  private HttpResponse<String> leave(final String code, final String key, final String attempt)
      throws Exception {
    val leave =
        Map.of(
            "clientEventId",
            UUID.randomUUID().toString(),
            "kind",
            "LEFT",
            "leftAt",
            clock.instant().toString());
    return call("POST", attemptPath(code, attempt) + "/leaves", null, key, List.of(leave), address);
  }

  private HttpResponse<String> result(final String code, final String key, final String attempt)
      throws Exception {
    return call("GET", attemptPath(code, attempt) + "/result", null, key, null, address);
  }

  private HttpResponse<String> picture(
      final String code, final String key, final String attempt, final String mediaId)
      throws Exception {
    return call(
        "GET", attemptPath(code, attempt) + "/pictures/" + mediaId, null, key, null, address);
  }

  // --- the teacher's side and the checks

  private static String newAddress() {
    val next = ADDRESSES.incrementAndGet();
    return "10.213." + next / 250 + "." + (next % 250 + 1);
  }

  private static Map<String, Object> releasing(final Map<String, Object> settings) {
    return with(
        with(
            settings,
            "release",
            Map.of(
                "score", "CLOSED",
                "responses", "CLOSED",
                "answers", "CLOSED",
                "explanations", "CLOSED")),
        "releaseAtHandIn",
        true);
  }

  private JsonNode assign(final String name, final int attempts) throws Exception {
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of(
                "questionSetId",
                examId,
                "settings",
                with(releasing(settings(name, classId)), "maxAttempts", attempts))),
        201);
  }

  private String linked(final JsonNode round) throws Exception {
    return switched(round, true);
  }

  private String switched(final JsonNode round, final boolean enabled) throws Exception {
    return api.json(api.put(teacher, path(round) + "/link", 0, Map.of("enabled", enabled)), 200)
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

  private String picture() {
    val row = new MediaEntity();
    row.setOwnerId(teacher.id());
    row.setObjectKey("media/" + teacher.id() + "/" + UUID.randomUUID());
    row.setStatus(MediaStatus.READY);
    row.setContentType(MediaApi.PNG);
    row.setSizeBytes(10);
    row.setCreatedAt(clock.instant());
    return media.save(row).getId().toString();
  }

  private static String tag(final String id) {
    return "![picture](img:" + id + ")";
  }

  private static String questionId(final JsonNode paper) {
    return paper
        .path("sections")
        .path(0)
        .path("questions")
        .path(0)
        .path("questionRevisionId")
        .asString();
  }

  private static Object right(final JsonNode paper) {
    return AttemptApi.answer(questionId(paper), Map.of("optionIds", List.of("A")), 0);
  }

  private JsonNode json(final HttpResponse<String> response, final int status) {
    return http.assertJsonBody(response, status);
  }

  private void assertCode(
      final int status, final String code, final HttpResponse<String> response) {
    assertEquals(code, json(response, status).path("code").asString());
  }

  private void assertNotFound(final HttpResponse<String> response) {
    assertCode(404, "EXAM_LINK_NOT_FOUND", response);
  }

  private void assertLimited(final HttpResponse<String> response) {
    assertCode(429, "RATE_LIMITED", response);
    assertTrue(response.headers().firstValue("Retry-After").isPresent());
  }

  private String problem(final HttpResponse<String> response) {
    val problem = json(response, response.statusCode());
    return response.statusCode()
        + "|"
        + problem.path("code").asString()
        + "|"
        + problem.path("title").asString()
        + "|"
        + problem.path("detail").asString();
  }

  private static String cacheControl(final HttpResponse<String> response) {
    return response.headers().firstValue("Cache-Control").orElse("");
  }

  private static void assertSecretsAbsent(final String body) {
    for (val secret : List.of(EXPLANATION, "answerKey", "correctOptionIds")) {
      assertFalse(body.contains(secret) && !body.contains("\"" + secret + "\":null"), body);
    }
  }

  private static Long id(final JsonNode round) {
    return Long.valueOf(round.path("id").asString());
  }

  private int seats(final JsonNode round) {
    return jdbc.sql("SELECT count(*) FROM exam_round_participant WHERE round_id = :id")
        .param("id", id(round))
        .query(Integer.class)
        .single();
  }

  private void mark(final String column, final String attemptId) {
    jdbc.sql(
            "UPDATE exam_round_participant SET "
                + column
                + " = now() WHERE (round_id, guest_id) ="
                + " (SELECT round_id, guest_id FROM exam_attempt WHERE id = :id)")
        .param("id", Long.valueOf(attemptId))
        .update();
  }

  /** Guests who have started the round, written straight to the tables. */
  private void fill(final JsonNode round, final int count, final String restricted) {
    jdbc.sql(
            "WITH made AS ("
                + " INSERT INTO exam_round_guest"
                + " (id, round_id, link_id, created_at, last_seen_at, name, token_hash)"
                + " SELECT nextval('exam_round_guest_id_seq'), l.round_id, l.id, now(), now(),"
                + " 'Filler', md5(random()::text) || md5(random()::text)"
                + " FROM exam_round_link l, generate_series(1, :count)"
                + " WHERE l.round_id = :round AND l.retired_at IS NULL"
                + " RETURNING id, round_id)"
                + " INSERT INTO exam_round_participant"
                + " (round_id, guest_id, entry, created_at, started_at, restricted_at)"
                + " SELECT round_id, id, 'LINK', now(), now(),"
                + " CASE WHEN CAST(:restricted AS text) IS NULL THEN NULL ELSE now() END FROM made")
        .param("count", count)
        .param("round", id(round))
        .param("restricted", restricted)
        .update();
  }

  private List<HttpResponse<String>> race(
      final int times, final Callable<HttpResponse<String>> call) throws Exception {
    val ready = new CountDownLatch(1);
    try (val pool = Executors.newFixedThreadPool(times)) {
      val futures = new ArrayList<Future<HttpResponse<String>>>();
      for (int i = 0; i < times; i++) {
        futures.add(
            pool.submit(
                () -> {
                  ready.await();
                  return call.call();
                }));
      }
      ready.countDown();
      val responses = new ArrayList<HttpResponse<String>>();
      for (val future : futures) {
        responses.add(future.get());
      }
      return responses;
    }
  }
}
