package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

/** A user's guide switches against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class GuidePreferenceApiTest {
  private static final String GUIDES = "/api/me/guides";
  private static final String IMPORT = GUIDES + "/import";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;

  @Test
  void aChoiceIsStoredAndReplacedByTheNextOne() throws Exception {
    // Given
    val user = user();

    // When
    http.assertJsonBody(put(user, "STUDENT", "start", false), 200);
    http.assertJsonBody(put(user, "STUDENT", "start", true), 200);

    // Then
    val items = items(user);
    assertEquals(1, items.size());
    assertEquals("start", items.get(0).path("key").asString());
    assertEquals(true, items.get(0).path("enabled").asBoolean());
  }

  @Test
  void theSameGuideKeepsASwitchPerRole() throws Exception {
    // Given
    val user = teacher();

    // When
    http.assertJsonBody(put(user, "STUDENT", "start", false), 200);
    http.assertJsonBody(put(user, "TEACHER", "start", true), 200);

    // Then
    val items = items(user);
    assertEquals(2, items.size());
    assertEquals("STUDENT", items.get(0).path("role").asString());
    assertEquals(false, items.get(0).path("enabled").asBoolean());
    assertEquals("TEACHER", items.get(1).path("role").asString());
    assertEquals(true, items.get(1).path("enabled").asBoolean());
  }

  @Test
  void someoneWhoDoesNotTeachCannotStoreATeacherGuide() throws Exception {
    // Given
    val user = user();
    val closed = Map.of("items", List.of(item("TEACHER", "start"), item("STUDENT", "start")));

    // When
    val refused = put(user, "TEACHER", "start", false);
    http.assertJsonBody(request(user, "POST", IMPORT, closed), 200);

    // Then
    assertEquals(403, refused.statusCode());
    val items = items(user);
    assertEquals(1, items.size());
    assertEquals("STUDENT", items.get(0).path("role").asString());
  }

  @Test
  void oneUserNeverSeesOrChangesAnothersChoices() throws Exception {
    // Given
    val owner = user();
    val other = user();
    http.assertJsonBody(put(owner, "STUDENT", "start", false), 200);

    // When
    val seen = items(other);
    http.assertJsonBody(put(other, "STUDENT", "start", true), 200);

    // Then
    assertEquals(0, seen.size());
    assertEquals(false, items(owner).get(0).path("enabled").asBoolean());
  }

  @Test
  void anImportClosesOnlyGuidesWithNoStoredChoice() throws Exception {
    // Given
    val user = user();
    http.assertJsonBody(put(user, "STUDENT", "start", true), 200);
    val closed = Map.of("items", List.of(item("STUDENT", "start"), item("STUDENT", "review")));

    // When
    http.assertJsonBody(request(user, "POST", IMPORT, closed), 200);
    http.assertJsonBody(request(user, "POST", IMPORT, closed), 200);

    // Then
    val items = items(user);
    assertEquals(2, items.size());
    assertEquals("review", items.get(0).path("key").asString());
    assertEquals(false, items.get(0).path("enabled").asBoolean());
    assertEquals("start", items.get(1).path("key").asString());
    assertEquals(true, items.get(1).path("enabled").asBoolean());
  }

  @Test
  void anAnonymousCallerIsRefused() throws Exception {
    // When & Then
    assertEquals(401, request(null, "GET", GUIDES, null).statusCode());
    assertEquals(401, put(null, "STUDENT", "start", false).statusCode());
    val closed = Map.of("items", List.of(item("STUDENT", "start")));
    assertEquals(401, request(null, "POST", IMPORT, closed).statusCode());
  }

  @Test
  void aBadRoleKeyOrBodyIsRefusedAndStoresNothing() throws Exception {
    // Given
    val user = user();
    val badImport = Map.of("items", List.of(item("STUDENT", "Not A Key")));
    val emptyImport = Map.of("items", List.of());

    // When & Then
    assertEquals(400, put(user, "GUEST", "start", false).statusCode());
    assertEquals(400, put(user, "STUDENT", "Not-A-Key", false).statusCode());
    assertEquals(400, put(user, "STUDENT", "k".repeat(65), false).statusCode());
    assertEquals(400, request(user, "PUT", GUIDES + "/STUDENT/start", Map.of()).statusCode());
    assertEquals(400, request(user, "POST", IMPORT, badImport).statusCode());
    assertEquals(400, request(user, "POST", IMPORT, emptyImport).statusCode());
    assertEquals(0, items(user).size());
  }

  private static Map<String, String> item(final String role, final String key) {
    return Map.of("role", role, "key", key);
  }

  private String user() {
    return signedIn("learner");
  }

  private String teacher() {
    return signedIn("instructor");
  }

  private String signedIn(final String role) {
    val subject = UUID.randomUUID().toString();
    identities.externalUser(subject);
    return TestJwtIssuer.jwt(subject, role);
  }

  private JsonNode items(final String token) throws Exception {
    return http.assertJsonBody(request(token, "GET", GUIDES, null), 200).path("items");
  }

  private HttpResponse<String> put(
      final String token, final String role, final String key, final boolean enabled)
      throws Exception {
    val path = GUIDES + "/" + role + "/" + key;
    return request(token, "PUT", path, Map.of("enabled", enabled));
  }

  private HttpResponse<String> request(
      final String token, final String method, final String path, final Object body)
      throws Exception {
    return http.request(port, method, path, token, body);
  }
}
