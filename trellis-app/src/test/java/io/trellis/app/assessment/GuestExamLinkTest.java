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
import java.util.function.Predicate;
import java.util.stream.Collectors;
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
  void aGuestBesideAClassReadsMarksOnlyAfterClosingAndALinkOnlyGuestAfterTheLastAttempt()
      throws Exception {
    // Given
    val besideClass = marked(releasing(settings("Beside a class", classId)));
    val linkOnly =
        marked(
            with(
                with(releasing(settings("Link only")), "audience", "LINK"), "classIds", List.of()));
    val classCode = linked(besideClass);
    val linkCode = linked(linkOnly);
    val classKey = guest(classCode, "A");
    val linkKey = guest(linkCode, "B");
    val onClass = json(start(classCode, classKey), 200);
    val onLink = json(start(linkCode, linkKey), 200);
    for (val paper : List.of(onClass, onLink)) {
      val own = paper == onClass;
      json(
          save(
              own ? classCode : linkCode,
              own ? classKey : linkKey,
              paper.path("id").asString(),
              right(paper)),
          200);
    }
    json(handIn(classCode, classKey, onClass.path("id").asString()), 200);
    json(handIn(linkCode, linkKey, onLink.path("id").asString()), 200);

    // When
    val held = result(classCode, classKey, onClass.path("id").asString());
    val shown = result(linkCode, linkKey, onLink.path("id").asString());
    close(besideClass);
    val closed = result(classCode, classKey, onClass.path("id").asString());

    // Then
    assertTrue(firstQuestion(json(held, 200)).has("response"), held.body());
    assertFalse(firstQuestion(json(held, 200)).has("mark"), held.body());
    assertFalse(firstQuestion(json(held, 200)).has("points"), held.body());
    assertEquals("RIGHT", firstQuestion(json(shown, 200)).path("mark").asString());
    assertSecretsAbsent(shown.body());
    assertEquals("RIGHT", firstQuestion(json(closed, 200)).path("mark").asString());
  }

  private JsonNode marked(final Map<String, Object> wanted) throws Exception {
    val release =
        Map.of(
            "score", "FINAL", "responses", "FINAL", "answers", "CLOSED", "explanations", "CLOSED");
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of("questionSetId", examId, "settings", with(wanted, "release", release))),
        201);
  }

  private static JsonNode firstQuestion(final JsonNode result) {
    return result.path("sections").path(0).path("questions").path(0);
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
  void guestsSavingAndHandingInTwiceWhileTheRoundClosesGetOnePaperEach() throws Exception {
    // Given
    val round = assign("Guest bell", 1);
    val code = linked(round);
    val calls = new ArrayList<Callable<HttpResponse<String>>>();
    val papers = new ArrayList<String>();
    for (int i = 0; i < 6; i++) {
      val key = guest(code, "G" + i);
      val id = json(start(code, key), 200).path("id").asString();
      val paper = json(read(code, key, id), 200);
      papers.add(id);
      calls.add(() -> save(code, key, id, right(paper)));
      calls.add(() -> handIn(code, key, id));
      calls.add(() -> handIn(code, key, id));
    }
    val version = api.json(api.get(teacher, path(round)), 200).path("version").asLong();
    calls.add(
        () ->
            api.command(
                teacher,
                path(round) + "/close",
                version,
                Map.of("reason", "Bell", "confirmRunning", true)));

    // When
    final List<HttpResponse<String>> responses = new ArrayList<>();
    try (val pool = Executors.newFixedThreadPool(calls.size())) {
      for (val result : pool.invokeAll(calls)) {
        responses.add(result.get());
      }
    }

    // Then both hand-ins answer alike, and a save counts exactly when it was taken
    json(responses.getLast(), 200);
    for (int i = 0; i < papers.size(); i++) {
      val id = Long.parseLong(papers.get(i));
      val saved = responses.get(3 * i);
      val receipt = json(responses.get(3 * i + 1), 200);
      assertEquals(receipt, json(responses.get(3 * i + 2), 200));
      if (saved.statusCode() != 200) {
        assertCode(409, "ATTEMPT_OVER", saved);
      }
      assertEquals(saved.statusCode() == 200 ? 1 : 0, receipt.path("answeredCount").asInt());
      for (val table : List.of("exam_grade", "exam_release")) {
        assertEquals(
            1,
            jdbc.sql("SELECT count(*) FROM " + table + " WHERE attempt_id = ?")
                .param(id)
                .query(Integer.class)
                .single());
      }
    }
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
    json(command(round, "restrict", guests(guestOf(firstId))), 200);
    json(command(round, "invalidate", guests(guestOf(secondId))), 200);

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

  @Test
  void theTeacherTellsGuestsApartOnEveryList() throws Exception {
    // Given: a class student, and two guests of one name, one with an email.
    val round = assign("Open day", 1);
    val code = linked(round);
    val attempts = new AttemptApi(api);
    val own = attempts.started(student, round);
    api.json(attempts.handIn(student, own, List.of(right(own))), 200);
    val withMail = json(create(code, "Mai Tran", "mai@example.test"), 201).path("key").asString();
    val bare = guest(code, "Mai Tran");
    val first = json(start(code, withMail), 200);
    json(handIn(code, withMail, first.path("id").asString()), 200);
    clock.advance(Duration.ofSeconds(5));
    val second = json(start(code, bare), 200);
    val firstGuest = guestOf(first.path("id").asString());
    val secondGuest = guestOf(second.path("id").asString());

    // When
    val response = api.get(teacher, path(round) + "/participants");
    val items = api.json(response, 200).path("items");

    // Then: one id each, and enough to tell the two apart.
    assertEquals(3, items.size());
    for (val item : items) {
      assertTrue(item.path("studentId").isNull() != item.path("guestId").isNull(), item.toString());
    }
    val seated = seat(items, "studentId", student.id().toString());
    assertEquals("AUDIENCE", seated.path("entry").asString());
    assertTrue(seated.path("email").isNull());
    val mailed = seat(items, "guestId", firstGuest);
    assertEquals("Mai Tran", mailed.path("name").asString());
    assertEquals("LINK", mailed.path("entry").asString());
    assertEquals("mai@example.test", mailed.path("email").asString());
    assertEquals("HANDED_IN", mailed.path("status").asString());
    assertTrue(mailed.path("handedInAt").isString());
    assertTrue(mailed.path("classIds").isEmpty());
    val working = seat(items, "guestId", secondGuest);
    assertEquals("Mai Tran", working.path("name").asString());
    assertTrue(working.path("email").isNull());
    assertEquals("IN_PROGRESS", working.path("status").asString());
    assertNotEquals(mailed.path("startedAt").asString(), working.path("startedAt").asString());
    assertNoCredentials(response.body(), withMail, bare);

    // When & Then: the paper says whose it is.
    val paperResponse = api.get(teacher, "/api/exam-attempts/" + first.path("id").asString());
    val paper = api.json(paperResponse, 200);
    assertEquals(firstGuest, paper.path("guestId").asString());
    assertTrue(paper.path("studentId").isNull());
    assertEquals("Mai Tran", paper.path("name").asString());
    assertEquals("mai@example.test", paper.path("email").asString());
    assertEquals("LINK", paper.path("entry").asString());
    assertNoCredentials(paperResponse.body(), withMail, bare);

    // When & Then: the gradebook holds the guest who handed in, in the round and in no class.
    val ofRound = "?roundId=" + round.path("id").asString();
    val rows = api.json(api.get(teacher, "/api/gradebook" + ofRound), 200).path("items");
    assertEquals(2, rows.size());
    val row = seat(rows, "guestId", firstGuest);
    assertTrue(row.path("studentId").isNull());
    assertTrue(row.path("classId").isNull());
    assertEquals("mai@example.test", row.path("email").asString());
    assertEquals("LINK", row.path("entry").asString());
    assertTrue(row.path("handedInAt").isString());
    assertEquals(
        "AUDIENCE", seat(rows, "studentId", student.id().toString()).path("entry").asString());
    val figures = figures(ofRound);
    assertEquals(2, figures.path("rows").asInt());
    assertEquals(0.5, figures.path("average").asDouble() / 10);
    val inClass = figures(ofRound + "&classId=" + classId);
    assertEquals(1, inClass.path("rows").asInt());
    assertEquals(10, inClass.path("average").asInt());
    val exported =
        api.post(teacher, "/api/gradebook/exports", Map.of("roundId", round.path("id").asString()));
    assertEquals(2, api.json(exported, 200).path("rows").size());
    assertNoCredentials(exported.body(), withMail, bare);
    assertEquals(
        1,
        api.json(api.get(teacher, "/api/gradebook" + ofRound + "&q=mai%40example"), 200)
            .path("items")
            .size());
  }

  @Test
  void aGuestIsMarkedByHandAndReadsTheResultOnlyOnceReleased() throws Exception {
    // Given: an essay round with a student and a guest who both handed in.
    val essays =
        api.json(api.post(teacher, AssessmentApi.EXAMS, essayExam()), 201).path("id").asString();
    val round =
        api.json(
            api.post(
                teacher,
                ROUNDS,
                Map.of(
                    "questionSetId",
                    essays,
                    "settings",
                    with(releasing(settings("Essay", classId)), "releaseAtHandIn", false))),
            201);
    val code = linked(round);
    val key = json(create(code, "Mai Tran", null), 201).path("key").asString();
    val paper = json(start(code, key), 200);
    val attempt = paper.path("id").asString();
    val written = AttemptApi.answer(questionId(paper), Map.of("text", "Because"), 0);
    json(save(code, key, attempt, written), 200);
    json(handIn(code, key, attempt), 200);
    val attempts = new AttemptApi(api);
    val own = attempts.started(student, round);
    val answered = AttemptApi.to(own, "why", Map.of("text", "Mine"));
    api.json(attempts.handIn(student, own, List.of(answered)), 200);
    val guestId = guestOf(attempt);

    // The notice names the round: it outlives what the guest typed.
    assertEquals(
        "Essay",
        jdbc.sql(
                "SELECT payload ->> 'subject' FROM outbox_event"
                    + " WHERE aggregate_type = 'ExamAttempt' AND aggregate_id = :id")
            .param("id", attempt)
            .query(String.class)
            .single());

    // When & Then: a waiting paper is refused, named as a guest's.
    val both =
        List.of(
            choice("studentId", student.id().toString(), own.path("id").asString(), 1),
            choice("guestId", guestId, attempt, 1));
    val refused = json(release(round, both), 422);
    assertEquals("EXAM_RELEASE_REFUSED", refused.path("code").asString());
    assertEquals(guestId, refused.path("guests").path("waiting").path(0).asString());
    assertEquals(student.id().toString(), refused.path("waiting").path(0).asString());

    // When both are scored, nothing is readable yet.
    for (val id : List.of(attempt, own.path("id").asString())) {
      val item = Map.of("questionRevisionId", questionId(paper), "points", 2);
      api.json(
          api.post(
              teacher,
              "/api/exam-attempts/" + id + "/grades",
              Map.of("gradeNumber", 1, "items", List.of(item))),
          200);
    }
    val stale =
        json(
            api.post(
                teacher,
                "/api/exam-attempts/" + attempt + "/grades",
                Map.of("gradeNumber", 1, "items", List.of())),
            409);
    assertEquals(guestId, stale.path("guestIds").path(0).asString());
    val waiting = json(result(code, key, attempt), 200);
    assertEquals("WAITING", waiting.path("status").asString());
    assertFalse(waiting.has("score"));
    assertFalse(waiting.has("sections"));

    // When student and guest are released together.
    val released =
        List.of(
            choice("studentId", student.id().toString(), own.path("id").asString(), 2),
            choice("guestId", guestId, attempt, 2));
    val items = json(release(round, released), 200).path("items");

    // Then
    assertEquals("RELEASED", seat(items, "guestId", guestId).path("paperStatus").asString());
    close(round);
    val result = json(result(code, key, attempt), 200);
    assertEquals("RELEASED", result.path("status").asString());
    assertEquals(2, result.path("score").asInt());
    api.json(api.get(student, AttemptApi.path(own) + "/result"), 200);
  }

  @Test
  void everyFilterAndCountAgreesWithWhatTheListShows() throws Exception {
    // Given: students and guests in every state a seat and its paper can be in.
    val round = essayRound();
    val code = linked(round);
    val attempts = new AttemptApi(api);
    val papers = new HashMap<String, String>();
    val students = new ArrayList<Person>(List.of(student));
    for (val name : List.of("Đào", "Ân", "an", "Mai", "Mai", "Bình", "Zed")) {
      val person = api.student();
      api.join(teacher, classId, person);
      jdbc.sql("UPDATE users SET display_name = :name WHERE id = :id")
          .param("name", name)
          .param("id", person.id())
          .update();
      students.add(person);
    }
    // 0 to mark, 1 ready, 2 released, 3 changed, 4 voided, 5 restricted, 6 working, 7 not started
    for (int i = 0; i < 6; i++) {
      val own = attempts.started(students.get(i), round);
      val answer = AttemptApi.to(own, "why", Map.of("text", "Because"));
      api.json(attempts.handIn(students.get(i), own, List.of(answer)), 200);
      papers.put("student" + i, own.path("id").asString());
    }
    attempts.started(students.get(6), round);
    for (val name : List.of("Đặng Khách", "mai")) {
      val key =
          json(create(code, name, "guest" + papers.size() + "@example.test"), 201)
              .path("key")
              .asString();
      val paper = json(start(code, key), 200);
      val attempt = paper.path("id").asString();
      val written = AttemptApi.answer(questionId(paper), Map.of("text", "Because"), 0);
      json(save(code, key, attempt, written), 200);
      json(handIn(code, key, attempt), 200);
      papers.put("guest " + name, attempt);
    }
    for (val id : List.of("student1", "student2", "student3")) {
      score(papers.get(id), 1, 2, null);
    }
    score(papers.get("guest mai"), 1, 2, null);
    json(
        release(
            round,
            List.of(
                choice("studentId", id(students.get(2)), papers.get("student2"), 2),
                choice("studentId", id(students.get(3)), papers.get("student3"), 2),
                choice("guestId", guestOf(papers.get("guest mai")), papers.get("guest mai"), 2))),
        200);
    score(papers.get("student3"), 2, 1, "Again");
    score(papers.get("guest mai"), 2, 1, "Again");
    json(
        command(
            round,
            "invalidate",
            Map.of("studentIds", List.of(id(students.get(4))), "reason", "Why")),
        200);
    json(
        command(
            round, "restrict", Map.of("studentIds", List.of(id(students.get(5))), "reason", "Why")),
        200);
    json(alias(round, guestOf(papers.get("guest Đặng Khách")), "Bí Danh"), 200);

    // When
    val all = listed(round, "");

    // Then: the list itself is what was set up.
    assertEquals(10, all.size());
    assertEquals(
        Set.of("TO_MARK", "READY", "RELEASED", "CHANGED", ""),
        all.stream()
            .map(seat -> seat.path("paperStatus").asString(""))
            .collect(Collectors.toSet()));

    // And every filter picks, in order, the seats whose own fields say so.
    for (val status : List.of("NOT_STARTED", "IN_PROGRESS", "HANDED_IN", "ABSENT", "RESTRICTED")) {
      agrees(round, all, "status=" + status, seat -> text(seat, "status").equals(status));
    }
    for (val paper : List.of("TO_MARK", "READY", "RELEASED", "CHANGED")) {
      agrees(round, all, "paperStatus=" + paper, seat -> text(seat, "paperStatus").equals(paper));
    }
    final Predicate<JsonNode> releasable =
        seat -> List.of("READY", "CHANGED").contains(text(seat, "paperStatus"));
    agrees(round, all, "paperStatus=READY&paperStatus=CHANGED", releasable);
    agrees(round, all, "entry=LINK", seat -> text(seat, "entry").equals("LINK"));
    agrees(round, all, "entry=AUDIENCE", seat -> text(seat, "entry").equals("AUDIENCE"));
    agrees(round, all, "classId=" + classId, seat -> !seat.path("classIds").isEmpty());
    agrees(round, all, "classId=999999999", seat -> false);
    agrees(round, all, "q=dang", seat -> text(seat, "name").equals("Đặng Khách"));
    agrees(round, all, "q=BI+DANH", seat -> text(seat, "alias").equals("Bí Danh"));
    agrees(round, all, "q=guest7%40", seat -> text(seat, "email").startsWith("guest7@"));
    agrees(
        round,
        all,
        "q=mai&entry=LINK&status=HANDED_IN&paperStatus=CHANGED",
        seat -> text(seat, "entry").equals("LINK") && text(seat, "name").equals("mai"));
    agrees(round, all, "q=mai&classId=" + classId + "&entry=LINK", seat -> false);

    // And the counts are those of the same rules.
    val counts = api.json(api.get(teacher, path(round) + "/participants/counts"), 200);
    assertEquals(all.size(), counts.path("total").asInt());
    assertEquals(all.stream().filter(releasable).count(), counts.path("releasable").asLong());
    assertEquals(2, counts.path("remindable").asInt());

    // And a paper's neighbours follow the same order.
    val opened =
        all.stream()
            .filter(seat -> !text(seat, "openAttemptId").isEmpty())
            .filter(seat -> text(seat, "voidedAt").isEmpty())
            .map(seat -> text(seat, "openAttemptId"))
            .toList();
    for (int i = 0; i < opened.size(); i++) {
      val paper = api.json(api.get(teacher, "/api/exam-attempts/" + opened.get(i)), 200);
      assertEquals(i == 0 ? "" : opened.get(i - 1), text(paper, "previousAttemptId"));
      assertEquals(i == opened.size() - 1 ? "" : opened.get(i + 1), text(paper, "nextAttemptId"));
    }

    // And a paper past its time reads as handed in before anything has stored that.
    clock.advance(Duration.ofMinutes(31));
    val overdue = listed(round, "");
    agrees(round, overdue, "status=HANDED_IN", seat -> text(seat, "status").equals("HANDED_IN"));
    agrees(round, overdue, "status=IN_PROGRESS", seat -> false);

    // And once the round is over, whoever never started is absent and nobody is reminded.
    close(round);
    agrees(
        round,
        listed(round, ""),
        "status=ABSENT",
        seat -> text(seat, "studentId").equals(id(students.get(7))));
    assertEquals(
        0,
        api.json(api.get(teacher, path(round) + "/participants/counts"), 200)
            .path("remindable")
            .asInt());
  }

  @Test
  void restrictAliasVoidAndRemindTakeGuestsBesideStudents() throws Exception {
    // Given
    val round = assign("Open day", 2);
    val code = linked(round);
    val key = guest(code, "A");
    val attempt = json(start(code, key), 200).path("id").asString();
    val guestId = guestOf(attempt);
    val elsewhere = linked(assign("Elsewhere", 1));
    val foreign = guestOf(json(start(elsewhere, guest(elsewhere, "C")), 200).path("id").asString());
    val who = student.id().toString();
    val both = Map.of("studentIds", List.of(who), "guestIds", List.of(guestId), "reason", "Why");

    // When & Then: restricted together, the guest's paper shuts; restored, it opens again.
    var items = json(command(round, "restrict", both), 200).path("items");
    assertEquals("RESTRICTED", seat(items, "guestId", guestId).path("status").asString());
    assertEquals("RESTRICTED", seat(items, "studentId", who).path("status").asString());
    assertCode(409, "ATTEMPT_BLOCKED", handIn(code, key, attempt));
    val again = json(command(round, "restrict", guests(guestId)), 409);
    assertEquals("EXAM_ROUND_PARTICIPANT_STATE", again.path("code").asString());
    assertTrue(again.path("detail").asString().startsWith("Not possible for guest "));
    items = json(command(round, "restore", both), 200).path("items");
    assertEquals("IN_PROGRESS", seat(items, "guestId", guestId).path("status").asString());
    json(leave(code, key, attempt), 200);

    // When & Then: a guest of another round, or nobody, is as unknown as an unknown student.
    for (val name : List.of("restrict", "restore", "invalidate")) {
      for (val unknown : List.of(foreign, "999999999", "x")) {
        assertCode(404, "EXAM_ROUND_PARTICIPANT_NOT_FOUND", command(round, name, guests(unknown)));
      }
      assertCode(422, "EXAM_ROUND_INVALID", command(round, name, Map.of("reason", "Why")));
    }
    assertCode(404, "EXAM_ROUND_PARTICIPANT_NOT_FOUND", alias(round, foreign, "Twin"));
    assertCode(
        404,
        "EXAM_ROUND_PARTICIPANT_NOT_FOUND",
        release(round, List.of(choice("guestId", foreign, attempt, 1))));
    val twice =
        release(
            round,
            List.of(
                Map.of(
                    "studentId", who, "guestId", guestId, "attemptId", attempt, "gradeNumber", 1)));
    assertCode(422, "EXAM_GRADE_INVALID", twice);

    // When & Then: an alias, which no other seat may take.
    items = json(alias(round, guestId, "Twin"), 200).path("items");
    assertEquals("Twin", seat(items, "guestId", guestId).path("alias").asString());
    assertCode(
        422,
        "EXAM_ROUND_INVALID",
        api.put(
            teacher,
            path(round) + "/participants/" + who + "/alias",
            0,
            Map.of("alias", "twin", "reason", "Why")));

    // When & Then: reminders never reach a guest, and do not count one.
    val named = remind(round, Map.of("guestIds", List.of(guestId), "text", "Hurry"));
    assertCode(422, "EXAM_ROUND_INVALID", named);
    assertEquals("guestIds", json(named, 422).path("errors").path(0).path("field").asString());
    assertCode(
        422,
        "EXAM_ROUND_INVALID",
        remind(
            round,
            Map.of("studentIds", List.of(who), "guestIds", List.of(guestId), "text", "Hurry")));
    val reminded = json(remind(round, Map.of("studentIds", List.of(who), "text", "Hurry")), 201);
    assertEquals(1, reminded.path("recipientCount").asInt());

    // When & Then: voided for good.
    items = json(command(round, "invalidate", guests(guestId)), 200).path("items");
    assertTrue(seat(items, "guestId", guestId).path("voidedAt").isString());
    assertCode(409, "EXAM_ROUND_PARTICIPANT_STATE", command(round, "invalidate", guests(guestId)));
    assertCode(409, "ATTEMPT_BLOCKED", handIn(code, key, attempt));
  }

  @Test
  void restrictingAGuestFreesAPlace() throws Exception {
    val round = assign("Full", 1);
    val code = linked(round);
    fill(round, 500, null);
    val key = guest(code, "Late");
    assertCode(409, "EXAM_GUEST_LIMIT_REACHED", start(code, key));
    val filler =
        jdbc.sql("SELECT min(guest_id) FROM exam_round_participant WHERE round_id = :id")
            .param("id", id(round))
            .query(String.class)
            .single();

    json(command(round, "restrict", guests(filler)), 200);

    json(start(code, key), 200);
  }

  @Test
  void onlyTheRoundsTeacherActsOnItsGuests() throws Exception {
    // Given
    val round = assign("Open day", 1);
    val code = linked(round);
    val key = guest(code, "A");
    val attempt = json(start(code, key), 200).path("id").asString();
    json(handIn(code, key, attempt), 200);
    val guestId = guestOf(attempt);
    val at = path(round);
    val command = Map.of("guestIds", List.of(guestId), "reason", "Why");
    val routes =
        List.of(
            new Route("GET", at + "/participants", null),
            new Route("GET", at + "/participants/counts", null),
            new Route("POST", at + "/participants/restrict", command),
            new Route("POST", at + "/participants/restore", command),
            new Route("POST", at + "/participants/invalidate", command),
            new Route(
                "PUT",
                at + "/guests/" + guestId + "/alias",
                Map.of("alias", "Twin", "reason", "Why")),
            new Route(
                "POST",
                at + "/releases",
                Map.of("papers", List.of(choice("guestId", guestId, attempt, 1)))),
            new Route(
                "POST", at + "/reminders", Map.of("guestIds", List.of(guestId), "text", "Hi")),
            new Route("GET", "/api/exam-attempts/" + attempt, null),
            new Route(
                "POST",
                "/api/exam-attempts/" + attempt + "/grades",
                Map.of("gradeNumber", 1, "items", List.of())));
    val otherTeacher = api.teacher();
    val stranger = api.student();

    // When & Then
    for (val route : routes) {
      assertEquals(404, send(route, otherTeacher.token(), null).statusCode(), route.path());
      assertEquals(403, send(route, student.token(), null).statusCode(), route.path());
      assertEquals(403, send(route, stranger.token(), null).statusCode(), route.path());
      assertEquals(401, send(route, null, key).statusCode(), route.path());
    }
    for (val path : List.of("/api/gradebook", "/api/gradebook/figures")) {
      val route = new Route("GET", path + "?roundId=" + round.path("id").asString(), null);
      assertEquals(403, send(route, student.token(), null).statusCode());
      assertEquals(403, send(route, stranger.token(), null).statusCode());
      assertEquals(401, send(route, null, key).statusCode());
    }
    assertTrue(
        api.json(
                api.get(otherTeacher, "/api/gradebook?roundId=" + round.path("id").asString()), 200)
            .path("items")
            .isEmpty());
    val items = api.json(api.get(teacher, at + "/participants"), 200).path("items");
    assertEquals("HANDED_IN", seat(items, "guestId", guestId).path("status").asString());
    assertTrue(seat(items, "guestId", guestId).path("alias").isNull());
  }

  private record Route(String method, String path, Object body) {}

  private HttpResponse<String> send(final Route route, final String token, final String key)
      throws Exception {
    return call(route.method(), route.path(), token, key, route.body(), address);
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

  private HttpResponse<String> command(final JsonNode round, final String name, final Object body)
      throws Exception {
    return api.post(teacher, path(round) + "/participants/" + name, body);
  }

  private static Map<String, Object> guests(final String guestId) {
    return Map.of("guestIds", List.of(guestId), "reason", "Why");
  }

  private HttpResponse<String> alias(final JsonNode round, final String guestId, final String alias)
      throws Exception {
    return api.put(
        teacher,
        path(round) + "/guests/" + guestId + "/alias",
        0,
        Map.of("alias", alias, "reason", "Why"));
  }

  private HttpResponse<String> remind(final JsonNode round, final Object body) throws Exception {
    return api.post(teacher, path(round) + "/reminders", body);
  }

  private HttpResponse<String> release(final JsonNode round, final List<?> papers)
      throws Exception {
    return api.post(teacher, path(round) + "/releases", Map.of("papers", papers));
  }

  private static Map<String, Object> choice(
      final String seat, final String id, final String attempt, final int gradeNumber) {
    return Map.of(seat, id, "attemptId", attempt, "gradeNumber", gradeNumber);
  }

  private JsonNode figures(final String query) throws Exception {
    return api.json(api.get(teacher, "/api/gradebook/figures" + query), 200);
  }

  private static JsonNode seat(final JsonNode items, final String field, final String id) {
    for (val item : items) {
      if (item.path(field).asString("").equals(id)) {
        return item;
      }
    }
    throw new AssertionError("No seat " + field + " " + id);
  }

  private String guestOf(final String attemptId) {
    return jdbc.sql("SELECT guest_id FROM exam_attempt WHERE id = :id")
        .param("id", Long.valueOf(attemptId))
        .query(String.class)
        .single();
  }

  private JsonNode essayRound() throws Exception {
    val essays =
        api.json(api.post(teacher, AssessmentApi.EXAMS, essayExam()), 201).path("id").asString();
    return api.json(
        api.post(
            teacher,
            ROUNDS,
            Map.of(
                "questionSetId",
                essays,
                "settings",
                with(releasing(settings("Essay", classId)), "releaseAtHandIn", false))),
        201);
  }

  private void score(
      final String attempt, final int gradeNumber, final int points, final String reason)
      throws Exception {
    val paper = api.json(api.get(teacher, "/api/exam-attempts/" + attempt), 200);
    val body = new HashMap<String, Object>();
    body.put("gradeNumber", gradeNumber);
    body.put("reason", reason);
    body.put("items", List.of(Map.of("questionRevisionId", questionId(paper), "points", points)));
    api.json(api.post(teacher, "/api/exam-attempts/" + attempt + "/grades", body), 200);
  }

  private List<JsonNode> listed(final JsonNode round, final String query) throws Exception {
    val items = new ArrayList<JsonNode>();
    api.json(api.get(teacher, path(round) + "/participants?first=100&" + query), 200)
        .path("items")
        .forEach(items::add);
    return items;
  }

  private void agrees(
      final JsonNode round,
      final List<JsonNode> all,
      final String query,
      final Predicate<JsonNode> expected)
      throws Exception {
    assertEquals(all.stream().filter(expected).toList(), listed(round, query), query);
  }

  private static String text(final JsonNode node, final String field) {
    val value = node.path(field);
    return value.isNull() || value.isMissingNode() ? "" : value.asString();
  }

  private static String id(final Person person) {
    return person.id().toString();
  }

  private static Map<String, Object> essayExam() {
    val wanted = new HashMap<>(exam("Essay", written(2, AssessmentApi.essay("why"))));
    wanted.put("essayRubricLabel", "Rubric");
    return wanted;
  }

  private void assertNoCredentials(final String body, final String... keys) {
    for (val key : keys) {
      assertFalse(body.contains(key), body);
    }
    // The database is shared, and another test may leave guests whose details, key included, are
    // already cleared.
    val hashes =
        jdbc.sql("SELECT token_hash FROM exam_round_guest WHERE token_hash IS NOT NULL")
            .query(String.class)
            .list();
    assertFalse(hashes.isEmpty());
    for (val hash : hashes) {
      assertFalse(body.contains(hash), body);
    }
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
