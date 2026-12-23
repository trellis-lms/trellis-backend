package io.trellis.app.video;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static io.trellis.app.support.TestJwtIssuer.serviceJwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.Actor;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.api.security.CaptionSourcePermissions;
import io.trellis.platform.security.authz.GrantSubjectType;
import io.trellis.platform.security.authz.PermissionResolver;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class CaptionSourceApiTest {
  private static final String SOURCES = "/api/video-caption-sources";

  @LocalServerPort private int port;

  private final TestApiClient http;
  // Proving a secret is stored nowhere means reading the raw rows, which no repository offers.
  private final JdbcClient jdbc;

  private final IdentityFixtures identities;
  private final RoleGrantStore grants;
  private final PermissionResolver permissions;

  @Test
  void aStaleSaveIsRefusedWithTheStoredPolicyAndChangesNothing() throws Exception {
    // Given: both admins read the same version, and the first one saves.
    val admin = admin();
    val opened = read(admin);
    val version = opened.path("version").asLong();
    val reordered = reversed(opened);
    val saved = http.assertJsonBody(save(admin, version, reordered), HttpStatus.OK.value());

    // When
    val stale = save(admin(), version, items(opened));

    // Then
    val problem = http.assertJsonBody(stale, HttpStatus.CONFLICT.value());
    assertEquals("CAPTION_POLICY_CONFLICT", problem.path("code").asString());
    assertEquals(saved.path("version"), problem.path("current").path("version"));
    assertEquals(order(saved), order(problem.path("current")));
    assertEquals(order(saved), order(read(admin)));

    // Restore the shared row for the other tests.
    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aSourceWithoutAWorkerAdapterCannotBeTurnedOn() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val withDeapi =
        items(opened).stream()
            .map(
                item -> {
                  val changed = new HashMap<>(item);
                  if (changed.get("source").equals("DEAPI")) {
                    changed.put("enabled", true);
                  }
                  return (Map<String, Object>) changed;
                })
            .toList();

    // When
    val response = save(admin, opened.path("version").asLong(), withDeapi);

    // Then
    http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertEquals(
        List.of("YOUTUBE", "DAMI", "SUPADATA"),
        opened
            .path("sources")
            .valueStream()
            .filter(source -> source.path("available").asBoolean())
            .map(source -> source.path("source").asString())
            .toList());
    assertEquals(opened.path("version"), read(admin).path("version"));
  }

  @Test
  void aWholeReorderLandsAtOnceAndIsOneHistoryEntry() throws Exception {
    // Given
    val admin = admin();
    val opened = read(admin);
    val reordered = reversed(opened);

    // When
    val saved =
        http.assertJsonBody(
            save(admin, opened.path("version").asLong(), reordered), HttpStatus.OK.value());

    // Then
    assertEquals(
        reordered.stream().map(item -> (String) item.get("source")).toList(), order(saved));
    val history =
        http.assertJsonBody(
            http.request(port, "GET", SOURCES + "/changes?first=1", admin, null),
            HttpStatus.OK.value());
    val entry = history.path("items").get(0);
    assertEquals("External user", entry.path("author").asString());
    // Reversing five sources lifts two; the middle one stays and the rest only sank.
    assertEquals(2, entry.path("changes").size());

    assertEquals(
        HttpStatus.OK.value(),
        save(admin, saved.path("version").asLong(), items(opened)).statusCode());
  }

  @Test
  void aSavedKeyIsSeenOnlyByTheWorker() throws Exception {
    // Given
    val admin = admin();
    val secret = "apify_api_" + UUID.randomUUID().toString().replace("-", "");

    // When
    val saved =
        http.request(port, "PUT", SOURCES + "/providers/APIFY/key", admin, Map.of("key", secret));
    val screen = http.request(port, "GET", SOURCES, admin, null);
    val history = http.request(port, "GET", SOURCES + "/changes", admin, null);
    val refused = http.request(port, "GET", SOURCES + "/provider-keys", admin, null);
    val read = http.request(port, "GET", SOURCES + "/provider-keys", worker(), null);

    // Then
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    for (val response : List.of(saved, screen, history, refused)) {
      assertFalse(response.body().contains(secret), response.body());
    }
    assertTrue(screen.body().contains(secret.substring(secret.length() - 4)), screen.body());
    assertEquals(HttpStatus.FORBIDDEN.value(), refused.statusCode(), refused.body());
    assertEquals("no-store", read.headers().firstValue("Cache-Control").orElse(""));
    assertEquals(
        secret, http.assertJsonBody(read, HttpStatus.OK.value()).get(0).path("key").asString());
    // Nothing stored holds it either.
    assertEquals(
        0,
        jdbc.sql(
                """
                SELECT (SELECT count(*) FROM caption_provider_key k
                         WHERE position(convert_to(:secret, 'UTF8') IN k.ciphertext) > 0)
                     + (SELECT count(*) FROM caption_source_change c
                         WHERE row_to_json(c)::text LIKE '%' || :secret || '%')
                     + (SELECT count(*) FROM audit_event a
                         WHERE row_to_json(a)::text LIKE '%' || :secret || '%')
                """)
            .param("secret", secret)
            .query(Integer.class)
            .single());

    assertEquals(
        HttpStatus.OK.value(),
        http.request(port, "DELETE", SOURCES + "/providers/APIFY/key", admin, null).statusCode());
  }

  @Test
  void aPersonGetsNothingFromTheWorkerRoleHoweverTheyHoldIt() throws Exception {
    // Given: the role in a token, a grant made before the role was service only, and a service
    // account that signs in the same native way as that person.
    val fromProvider = jwt(UUID.randomUUID().toString(), "transcript-worker");
    val person = identities.nativeUser(UserStatus.ACTIVE);
    val program = identities.serviceUser();
    grantTranscriptWorker(person, GrantSubjectType.USER);
    grantTranscriptWorker(program, GrantSubjectType.SERVICE);
    val keys = SOURCES + "/provider-keys";

    // When
    val byToken = http.request(port, "GET", keys, fromProvider, null);
    val byGrant = readsKeys(person);
    val byService = readsKeys(program);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), byToken.statusCode(), byToken.body());
    assertFalse(byGrant);
    assertTrue(byService);
  }

  private void grantTranscriptWorker(final Long userId, final GrantSubjectType type) {
    identities
        .tx()
        .executeWithoutResult(
            tx ->
                grants.grant(
                    userId,
                    type,
                    "transcript-worker",
                    ResourceScope.global(),
                    Instant.now(),
                    "caption-source-test",
                    null));
  }

  private boolean readsKeys(final Long userId) {
    val actor = Actor.user(userId.toString(), Set.of(), Set.of());
    return permissions.permissionsOf(actor, ResourceScope.global()).stream()
        .anyMatch(held -> held.value().equals(CaptionSourcePermissions.READ_KEYS));
  }

  private static String worker() {
    return serviceJwt(UUID.randomUUID().toString(), "transcript-worker");
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private JsonNode read(final String token) throws Exception {
    return http.assertJsonBody(
        http.request(port, "GET", SOURCES, token, null), HttpStatus.OK.value());
  }

  private HttpResponse<String> save(
      final String token, final long version, final List<Map<String, Object>> sources)
      throws Exception {
    return http.request(
        port,
        "PUT",
        SOURCES,
        token,
        Map.of("sources", sources),
        Map.of("If-Match", "\"" + version + "\""));
  }

  private static List<Map<String, Object>> items(final JsonNode view) {
    return view.path("sources")
        .valueStream()
        .map(
            source -> {
              final Map<String, Object> item = new HashMap<>();
              item.put("source", source.path("source").asString());
              item.put("enabled", source.path("enabled").asBoolean());
              item.put("dailyCostCapMicros", numberOrNull(source.path("dailyCostCapMicros")));
              item.put("dailyCallCap", numberOrNull(source.path("dailyCallCap")));
              return item;
            })
        .toList();
  }

  private static List<Map<String, Object>> reversed(final JsonNode view) {
    val items = new ArrayList<>(items(view));
    Collections.reverse(items);
    return items;
  }

  private static Long numberOrNull(final JsonNode node) {
    return node.isNumber() ? node.asLong() : null;
  }

  private static List<String> order(final JsonNode view) {
    return view.path("sources").valueStream().map(item -> item.path("source").asString()).toList();
  }
}
