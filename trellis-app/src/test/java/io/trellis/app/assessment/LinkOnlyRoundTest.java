package io.trellis.app.assessment;

import static io.trellis.app.assessment.RoundApi.ROUNDS;
import static io.trellis.app.assessment.RoundApi.path;
import static io.trellis.app.assessment.RoundApi.settings;
import static io.trellis.app.assessment.RoundApi.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.assessment.AssessmentApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.time.MutableClock;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** A round for its link alone: no class and no student is named. */
@SecurityTestContext
@RequiredArgsConstructor
class LinkOnlyRoundTest {
  private static final String LINKS = "/api/me/exam-links/";
  private static final String GUEST_LINKS = "/api/guest/exam-links/";
  private static final String KEY_HEADER = "X-Trellis-Guest-Key";
  private static final String GRADEBOOK = "/api/gradebook";
  private static final String NO_AUDIENCE = "EXAM_ROUND_NO_AUDIENCE";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final MutableClock clock;
  private RoundApi api;
  private AttemptApi attempts;
  private Person teacher;
  private Person stranger;
  private Person member;
  private String classId;
  private String examId;

  @BeforeEach
  void aTeacherWhoseClassIsNotAsked() throws Exception {
    api = new RoundApi(http, identities, port);
    attempts = new AttemptApi(api);
    clock.freeze();
    teacher = api.teacher();
    stranger = api.student();
    classId = api.createClass(teacher, "Alpha");
    member = api.student();
    api.join(teacher, classId, member);
    examId = api.createExam(teacher, "Fractions");
  }

  @Test
  void theLinkComesWithTheRoundAndStaysOnOnceGivenOut() throws Exception {
    // Given: a draft whose link the teacher switches off again.
    val round = api.json(create(forLink("Open day"), true), 201);
    val link = api.json(api.get(teacher, path(round) + "/link"), 200);
    assertTrue(link.path("enabled").asBoolean());
    switched(round, false);

    // When & Then: it opens only with the link on, which then stays on.
    assertCode(409, NO_AUDIENCE, open(round));
    assertEquals(link.path("code").asString(), switched(round, true));
    api.json(open(round), 200);
    assertCode(409, NO_AUDIENCE, link(round, false));
    api.json(api.post(teacher, path(round) + "/link/replacement", null), 200);
    val view = api.json(api.get(teacher, path(round)), 200);
    assertEquals("LINK", view.path("settings").path("audience").asString());
    assertTrue(view.path("classes").isEmpty());

    // And one made to open at once opens with its link on.
    val now = api.json(create(forLink("Now"), false), 201);
    assertEquals("OPEN", api.json(api.get(teacher, path(now)), 200).path("state").asString());
    assertCode(409, NO_AUDIENCE, link(now, false));
  }

  @Test
  void aRoundForItsLinkNamesNobodyAndTheOthersStillMust() throws Exception {
    val named = with(forLink("Named"), "classIds", List.of(classId));
    assertCode(422, "EXAM_ROUND_INVALID", create(named, true));
    val chosen = with(forLink("Chosen"), "studentIds", List.of(stranger.id().toString()));
    assertCode(422, "EXAM_ROUND_INVALID", create(chosen, true));
    assertCode(422, "EXAM_ROUND_INVALID", create(settings("No class"), true));
    assertCode(
        422,
        "EXAM_ROUND_INVALID",
        create(with(forLink("No student"), "audience", "STUDENTS"), true));
  }

  @Test
  void anEditMovesAScheduledRoundToItsLinkAndBack() throws Exception {
    // Given
    val opens = clock.instant().plus(Duration.ofDays(1));
    val round = api.json(create(timed(settings("Later", classId), opens), false), 201);

    // When
    val toLink = api.json(update(round, timed(forLink("Later"), opens)), 200);

    // Then
    assertEquals("SCHEDULED", toLink.path("state").asString());
    assertTrue(toLink.path("classes").isEmpty());
    assertCode(409, NO_AUDIENCE, link(round, false));

    // And back to a class, which leaves the link as it was and lets it go off.
    api.json(update(round, timed(settings("Later", classId), opens)), 200);
    assertTrue(api.json(api.get(teacher, path(round) + "/link"), 200).path("enabled").asBoolean());
    api.json(link(round, false), 200);
  }

  @Test
  void aRestrictionStaysInSightWhenTheRoundMovesToItsLink() throws Exception {
    // Given: a class student restricted before the round opens.
    val opens = clock.instant().plus(Duration.ofDays(1));
    val round = api.json(create(timed(settings("Later", classId), opens), false), 201);
    val restricted =
        Map.of("studentIds", List.of(member.id().toString()), "reason", "Not this one");
    api.json(api.post(teacher, path(round) + "/participants/restrict", restricted), 200);

    // When
    api.json(update(round, timed(forLink("Later"), opens)), 200);

    // Then: still listed and counted.
    val seats = items(api.get(teacher, path(round) + "/participants"));
    assertEquals(1, seats.size());
    assertEquals("RESTRICTED", seats.getFirst().path("status").asString());
    assertTrue(seats.getFirst().path("reachable").asBoolean());
    assertEquals(
        1,
        api.json(api.get(teacher, path(round) + "/participants/counts"), 200)
            .path("total")
            .asInt());

    // And restored, they reach the round through the link.
    api.json(api.post(teacher, path(round) + "/participants/restore", restricted), 200);
    api.json(open(round), 200);
    val code = api.json(api.get(teacher, path(round) + "/link"), 200).path("code").asString();
    api.json(api.post(member, LINKS + code + "/attempts", null), 200);
    val listed = items(api.get(teacher, path(round) + "/participants"));
    assertEquals(1, listed.size());
    assertEquals("LINK", listed.getFirst().path("entry").asString());
  }

  @Test
  void strangersAndGuestsTakeItAndTheTeacherSeesThem() throws Exception {
    // Given
    val round = api.json(create(forLink("Open day"), true), 201);
    val code = switched(round, true);
    api.json(open(round), 200);

    // When: a signed-in person in no class of the round and a guest both hand in.
    val paper = api.json(api.post(stranger, LINKS + code + "/attempts", null), 200);
    api.json(attempts.handIn(stranger, paper, List.of(right(paper))), 200);
    val key =
        api.json(guest("POST", code + "/guests", null, Map.of("name", "Mai Tran")), 201)
            .path("key")
            .asString();
    val guestPaper = api.json(guest("POST", code + "/attempts", key, null), 200);
    val handInPath = code + "/attempts/" + guestPaper.path("id").asString() + "/hand-in";
    api.json(guest("POST", handInPath, key, null), 200);

    // Then: the round is the stranger's, in no class.
    val item = api.json(api.get(stranger, AttemptApi.MINE), 200).path("items").path(0);
    assertEquals(round.path("id").asString(), item.path("id").asString());
    assertTrue(item.path("classId").isNull());

    // Then: the teacher's list holds it, under no class.
    val listed = items(api.get(teacher, ROUNDS)).getFirst();
    assertTrue(listed.path("classes").isEmpty());
    assertEquals(2, listed.path("participantCount").asInt());
    assertTrue(items(api.get(teacher, ROUNDS + "?classId=" + classId)).isEmpty());

    // Then: both seats are on the people list, and a reminder reaches nobody.
    val seats = items(api.get(teacher, path(round) + "/participants"));
    assertEquals(2, seats.size());
    for (val seat : seats) {
      assertEquals("LINK", seat.path("entry").asString());
      assertTrue(seat.path("classIds").isEmpty());
    }
    val counts = api.json(api.get(teacher, path(round) + "/participants/counts"), 200);
    assertEquals(2, counts.path("total").asInt());
    assertEquals(0, counts.path("remindable").asInt());
    assertCode(
        422,
        "EXAM_ROUND_INVALID",
        api.post(teacher, path(round) + "/reminders", Map.of("text", "Please hand in")));

    // Then: the gradebook and its export hold them, and no class figure does.
    assertEquals(2, items(api.get(teacher, GRADEBOOK)).size());
    assertEquals(2, api.json(api.get(teacher, GRADEBOOK + "/figures"), 200).path("rows").asInt());
    val ofClass = api.json(api.get(teacher, GRADEBOOK + "/figures?classId=" + classId), 200);
    assertEquals(0, ofClass.path("rows").asInt());
    assertTrue(ofClass.path("average").isNull());
    val export =
        api.json(
            api.post(
                teacher, GRADEBOOK + "/exports", Map.of("roundId", round.path("id").asString())),
            200);
    assertEquals(2, export.path("rows").size());
  }

  private HttpResponse<String> create(final Map<String, Object> settings, final boolean draft)
      throws Exception {
    return api.post(
        teacher, ROUNDS, Map.of("questionSetId", examId, "settings", settings, "draft", draft));
  }

  private HttpResponse<String> open(final JsonNode round) throws Exception {
    return api.command(teacher, path(round) + "/open", version(round), null);
  }

  private HttpResponse<String> update(final JsonNode round, final Map<String, Object> settings)
      throws Exception {
    return api.put(teacher, path(round), version(round), Map.of("settings", settings));
  }

  private long version(final JsonNode round) throws Exception {
    return api.json(api.get(teacher, path(round)), 200).path("version").asLong();
  }

  private HttpResponse<String> link(final JsonNode round, final boolean enabled) throws Exception {
    return api.put(teacher, path(round) + "/link", 0, Map.of("enabled", enabled));
  }

  private String switched(final JsonNode round, final boolean enabled) throws Exception {
    return api.json(link(round, enabled), 200).path("code").asString();
  }

  private HttpResponse<String> guest(
      final String method, final String at, final String key, final Object body) throws Exception {
    final Map<String, String> headers = key == null ? Map.of() : Map.of(KEY_HEADER, key);
    return http.request(port, method, GUEST_LINKS + at, null, body, headers);
  }

  private List<JsonNode> items(final HttpResponse<String> response) {
    val items = new ArrayList<JsonNode>();
    api.json(response, 200).path("items").forEach(items::add);
    return items;
  }

  private void assertCode(
      final int status, final String code, final HttpResponse<String> response) {
    assertEquals(code, api.json(response, status).path("code").asString());
  }

  private static Map<String, Object> forLink(final String name) {
    return with(settings(name), "audience", "LINK");
  }

  private static Map<String, Object> timed(
      final Map<String, Object> settings, final Instant opens) {
    return with(
        with(settings, "opensAt", opens.toString()),
        "closesAt",
        opens.plus(Duration.ofHours(1)).toString());
  }

  private static Object right(final JsonNode paper) {
    return AttemptApi.to(paper, "one", Map.of("optionIds", List.of("A")));
  }
}
