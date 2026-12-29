package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** Sending feedback and the administrators' list of it, against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class FeedbackApiTest {
  private static final String SEND = "/api/feedback";
  private static final String ADMIN = "/api/admin/feedback";
  private static final int SENDS_PER_HOUR = 10;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc; // Reads what the API does not return and aligns timestamps.

  @Test
  void theAdministratorSeesWhatWasSentAndWhoSentItWithoutQueryOrFragment() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val sender = identities.externalUser(subject);
    val tag = tag();
    val request = body(tag + "\r\nsecond line", "/learn/classes?token=secret#part");

    // When
    val sent = http.assertJsonBody(send(jwt(subject, "learner"), request), 201);

    // Then
    val items = list(admin(), "?q=" + tag).path("items");
    assertEquals(1, items.size());
    val item = items.get(0);
    assertEquals(sent.path("id").asString(), item.path("id").asString());
    assertEquals("PROBLEM", item.path("kind").asString());
    assertEquals("NEW", item.path("state").asString());
    assertEquals(tag + "\nsecond line", item.path("message").asString());
    assertEquals("/learn/classes", item.path("pagePath").asString());
    assertEquals("vi", item.path("uiLanguage").asString());
    assertEquals(sender.toString(), item.path("sender").path("id").asString());
    assertEquals("External user", item.path("sender").path("displayName").asString());
  }

  @Test
  void badInputIsRefusedAndStoresNothing() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val sender = identities.externalUser(subject);
    val token = jwt(subject, "learner");

    // When & Then
    assertEquals(400, send(token, body("  ", "/learn")).statusCode());
    assertEquals(400, send(token, body("m".repeat(2001), "/learn")).statusCode());
    assertEquals(400, send(token, body("nul\u0000byte", "/learn")).statusCode());
    assertEquals(400, send(token, body("text", "https://elsewhere.example.test/x")).statusCode());
    assertEquals(400, send(token, body("text", "//elsewhere.example.test")).statusCode());
    assertEquals(400, send(token, body("text", "/" + "p".repeat(500))).statusCode());
    val badLanguage = body("text", "/learn");
    badLanguage.put("uiLanguage", "not a language");
    assertEquals(400, send(token, badLanguage).statusCode());
    assertEquals(0, stored(sender));
  }

  @Test
  void theLongestMessageIsKeptAndThePageIsOptional() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val sender = identities.externalUser(subject);
    val request = body("m".repeat(2000), null);

    // When
    val response = send(jwt(subject, "learner"), request);

    // Then
    assertEquals(201, response.statusCode(), response.body());
    assertEquals(1, stored(sender));
  }

  @Test
  void aResendIsStoredOnceAndAnothersKeyIsTheirOwn() throws Exception {
    // Given
    val first = UUID.randomUUID().toString();
    val second = UUID.randomUUID().toString();
    val firstId = identities.externalUser(first);
    val secondId = identities.externalUser(second);
    val key = UUID.randomUUID().toString();

    // When
    val sent = send(jwt(first, "learner"), body("once", "/a"), key);
    val again = send(jwt(first, "learner"), body("once", "/a"), key);
    val other = send(jwt(second, "learner"), body("mine", "/a"), key);

    // Then
    assertEquals(
        http.assertJsonBody(sent, 201).path("id").asString(),
        http.assertJsonBody(again, 201).path("id").asString());
    assertEquals(201, other.statusCode(), other.body());
    assertEquals(1, stored(firstId));
    assertEquals(1, stored(secondId));
  }

  @Test
  void onePersonCannotSendPastTheirHourlyLimit() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val sender = identities.externalUser(subject);
    val token = jwt(subject, "learner");
    for (int i = 0; i < SENDS_PER_HOUR; i++) {
      assertEquals(201, send(token, body("message " + i, "/a")).statusCode());
    }

    // When
    val refused = send(token, body("one too many", "/a"));

    // Then
    assertEquals(429, refused.statusCode(), refused.body());
    assertEquals(SENDS_PER_HOUR, stored(sender));
  }

  @Test
  void onlySignedInPeopleSendAndOnlyThePermissionReadsAndChanges() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    val learner = jwt(subject, "learner");
    val id = http.assertJsonBody(send(learner, body(tag(), "/a")), 201).path("id").asString();
    val machine = UUID.randomUUID().toString();
    identities.externalService(machine);

    // When & Then
    assertEquals(401, send(null, body("anonymous", "/a")).statusCode());
    assertEquals(403, send(serviceJwt(machine, "learner"), body("machine", "/a")).statusCode());
    assertEquals(401, get(null, ADMIN).statusCode());
    assertEquals(403, get(learner, ADMIN).statusCode());
    assertEquals(403, change(learner, id, "\"1\"", "DONE").statusCode());
    assertEquals(403, get(jwt(subject, "instructor"), ADMIN).statusCode());
  }

  @Test
  void pagingWalksEqualTimestampsOnceEachNewestIdFirst() throws Exception {
    // Given
    val tag = tag();
    val sent = new ArrayList<String>();
    val token = sender();
    for (int i = 0; i < 5; i++) {
      sent.add(
          http.assertJsonBody(send(token, body(tag + " " + i, "/a")), 201).path("id").asString());
    }
    val instant = OffsetDateTime.ofInstant(Instant.parse("2030-01-01T00:00:00Z"), ZoneOffset.UTC);
    jdbc.sql("UPDATE user_feedback SET created_at = :at WHERE message LIKE :tag")
        .param("at", instant)
        .param("tag", tag + "%")
        .update();

    // When
    val seen = new ArrayList<String>();
    var query = "?q=" + tag + "&first=2";
    var page = list(admin(), query);
    while (true) {
      page.path("items").forEach(item -> seen.add(item.path("id").asString()));
      if (!page.path("hasNext").asBoolean()) {
        break;
      }
      page = list(admin(), query + "&after=" + page.path("nextCursor").asString());
    }

    // Then
    assertEquals(sent.reversed(), seen);
  }

  @Test
  void searchIsLiteralAndFiltersByKindAndState() throws Exception {
    // Given
    val tag = tag();
    val token = sender();
    val percent = send(token, body(tag + " 100% sure", "/a"));
    val idea = body(tag + " under_score", "/a");
    idea.put("kind", "IDEA");
    val underscore = send(token, idea);
    val plain = send(token, body(tag + " 100 sure underXscore", "/a"));
    val percentId = http.assertJsonBody(percent, 201).path("id").asString();
    val underscoreId = http.assertJsonBody(underscore, 201).path("id").asString();
    val plainId = http.assertJsonBody(plain, 201).path("id").asString();
    http.assertJsonBody(change(admin(), plainId, "\"1\"", "DONE"), 200);

    // When & Then
    assertEquals(List.of(percentId), ids(list(admin(), search("100% s"))));
    assertEquals(List.of(underscoreId), ids(list(admin(), search("under_"))));
    assertEquals(List.of(underscoreId), ids(list(admin(), search(tag) + "&kind=IDEA")));
    assertEquals(List.of(plainId), ids(list(admin(), search(tag) + "&state=DONE")));
    assertEquals(400, get(admin(), ADMIN + "?kind=BUG").statusCode());
    assertEquals(400, get(admin(), ADMIN + "?state=OPEN").statusCode());
    assertEquals(400, get(admin(), ADMIN + "?first=0").statusCode());
    assertEquals(400, get(admin(), ADMIN + "?after=not-a-cursor").statusCode());
    assertEquals(400, get(admin(), ADMIN + "?q=" + "q".repeat(201)).statusCode());
  }

  @Test
  void aStateChangeNeedsTheVersionThatWasReadAndIsAudited() throws Exception {
    // Given
    val id = http.assertJsonBody(send(sender(), body(tag(), "/a")), 201).path("id").asString();

    // When
    val seen = change(admin(), id, "\"1\"", "SEEN");
    val stale = change(admin(), id, "\"1\"", "DONE");
    val malformed = change(admin(), id, "1", "DONE");
    val missing = change(admin(), "999999999", "\"1\"", "DONE");

    // Then
    assertEquals("SEEN", http.assertJsonBody(seen, 200).path("state").asString());
    assertEquals("\"2\"", seen.headers().firstValue("ETag").orElseThrow());
    assertEquals(412, stale.statusCode(), stale.body());
    assertEquals(400, malformed.statusCode(), malformed.body());
    assertEquals(404, missing.statusCode(), missing.body());
    assertEquals(
        "SEEN",
        jdbc.sql("SELECT state FROM user_feedback WHERE id = :id")
            .param("id", Long.parseLong(id))
            .query(String.class)
            .single());
    assertEquals(
        1,
        jdbc.sql(
                "SELECT count(*) FROM audit_event WHERE action = 'identity.feedback.state-changed'"
                    + " AND aggregate_id = :id")
            .param("id", id)
            .query(Integer.class)
            .single());
  }

  private String sender() {
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    return jwt(subject, "learner");
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String tag() {
    return "tag" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }

  private static String search(final String text) {
    return "?q=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
  }

  private static Map<String, Object> body(final String message, final String pagePath) {
    final Map<String, Object> body = new HashMap<>();
    body.put("kind", "PROBLEM");
    body.put("message", message);
    body.put("pagePath", pagePath);
    body.put("uiLanguage", "vi");
    return body;
  }

  private static List<String> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("id").asString()).toList();
  }

  private int stored(final Long userId) {
    return jdbc.sql("SELECT count(*) FROM user_feedback WHERE user_id = :id")
        .param("id", userId)
        .query(Integer.class)
        .single();
  }

  private HttpResponse<String> send(final String token, final Map<String, Object> body)
      throws Exception {
    return send(token, body, UUID.randomUUID().toString());
  }

  private HttpResponse<String> send(
      final String token, final Map<String, Object> body, final String key) throws Exception {
    return http.request(
        port, "POST", SEND, token, body, Map.of(HttpHeaderNames.IDEMPOTENCY_KEY, key));
  }

  private HttpResponse<String> get(final String token, final String path) throws Exception {
    return http.request(port, "GET", path, token, null);
  }

  private JsonNode list(final String token, final String query) throws Exception {
    return http.assertJsonBody(get(token, ADMIN + query), 200);
  }

  private HttpResponse<String> change(
      final String token, final String id, final String ifMatch, final String state)
      throws Exception {
    return http.request(
        port,
        "PUT",
        ADMIN + "/" + id + "/state",
        token,
        Map.of("state", state),
        Map.of("If-Match", ifMatch));
  }
}
