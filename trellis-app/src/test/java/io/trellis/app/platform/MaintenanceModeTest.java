package io.trellis.app.platform;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.support.MaintenanceStateCache;
import io.trellis.app.platform.application.usecase.maintenance.UpdateMaintenanceUseCase;
import io.trellis.app.platform.domain.maintenance.MaintenanceSetting;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class MaintenanceModeTest {
  private static final String PATH = "/api/platform/maintenance";
  private static final String GUARDED_PATH = "/api/platform/audit-events";
  private static final String READER_ROLE = "learner";

  private static final long CACHE_TTL_SECONDS = 5;

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final MaintenanceSettings settings;
  private final MaintenanceStateCache cache;
  private final TransactionTemplate transactions;

  @AfterEach
  void switchOff() throws Exception {
    // The singleton row is shared by every test in the context.
    val current = status();
    if (current.path("enabled").asBoolean()) {
      assertEquals(200, put(admin(), false, "", "", current.path("version").asLong()).statusCode());
    }
  }

  @Test
  void nonAdminIsBlockedWhileOnAndAdminPasses() throws Exception {
    // Given
    turnOn("Back soon", "Scheduled upgrade");

    // When
    val blocked = http.request(port, "GET", GUARDED_PATH, reader(), null);
    val admitted = http.request(port, "GET", GUARDED_PATH, admin(), null);

    // Then
    assertEquals(503, blocked.statusCode(), blocked.body());
    assertEquals("MAINTENANCE_MODE", http.assertJsonBody(blocked, 503).path("code").asString());
    assertTrue(blocked.headers().firstValue("Retry-After").isPresent());
    assertEquals(200, admitted.statusCode(), admitted.body());
  }

  @Test
  void allowlistedPathsPassForVisitorsWhileOn() throws Exception {
    // Given
    turnOn("Back soon", "Scheduled upgrade");

    // When
    val statusAsVisitor = http.request(port, "GET", PATH, null, null);
    val me = http.request(port, "GET", "/api/me/capabilities", reader(), null);
    val login =
        http.request(
            port,
            "POST",
            "/api/auth/login",
            null,
            Map.of("email", "nobody@example.test", "password", "wrong-password"));
    val writeAsVisitor =
        http.request(
            port,
            "PUT",
            PATH,
            reader(),
            Map.of("enabled", false, "title", "", "message", "", "expectedVersion", 1));

    // Then
    assertEquals(200, statusAsVisitor.statusCode(), statusAsVisitor.body());
    assertNotEquals(503, me.statusCode());
    assertNotEquals(503, login.statusCode());
    assertEquals(503, writeAsVisitor.statusCode());
    val view = http.assertJsonBody(statusAsVisitor, 200);
    assertTrue(view.path("enabled").asBoolean());
    assertEquals("Back soon", view.path("title").asString());
    assertTrue(view.path("updatedBy").isMissingNode(), "the editor must not be exposed");
  }

  @Test
  void anonymousCallerIsBlockedWhileOn() throws Exception {
    // Given
    turnOn("Back soon", "Scheduled upgrade");

    // When
    val response = http.request(port, "GET", GUARDED_PATH, null, null);

    // Then
    // Authentication runs before the gate, so on a protected path an anonymous caller never gets
    // as far as the maintenance answer; the gate's own anonymous branch is covered in its unit
    // test.
    assertEquals(401, response.statusCode(), response.body());
    assertTrue(status().path("enabled").asBoolean());
  }

  @Test
  void statusReadServesTheCachedValueAndSaysHowLongToKeepIt() throws Exception {
    // Given
    val primed = http.request(port, "GET", PATH, null, null);
    val before = http.assertJsonBody(primed, 200);

    // When
    // A write that bypasses the use case leaves this node's cache untouched, as another node's
    // would.
    transactions.executeWithoutResult(
        tx ->
            settings.update(
                MaintenanceSetting.of(true, "Direct", "Written behind the cache"),
                before.path("version").asLong(),
                Instant.now(),
                null));
    val served = http.request(port, "GET", PATH, null, null);
    cache.evictAfterCommit();

    // Then
    assertEquals(false, http.assertJsonBody(served, 200).path("enabled").asBoolean());
    assertEquals(
        "max-age=" + CACHE_TTL_SECONDS + ", public",
        served.headers().firstValue("Cache-Control").orElse(""));
    assertTrue(status().path("enabled").asBoolean(), "an evicted cache reads the new row");
  }

  @Test
  void staleVersionIsRejectedWithConflict() throws Exception {
    // Given
    val version = status().path("version").asLong();
    assertEquals(200, put(admin(), true, "Back soon", "Upgrade", version).statusCode());

    // When
    val stale = put(admin(), true, "Other", "Other text", version);

    // Then
    assertEquals(409, stale.statusCode(), stale.body());
    assertEquals("MAINTENANCE_CONFLICT", http.assertJsonBody(stale, 409).path("code").asString());
  }

  @Test
  void writeWithoutThePermissionIsForbidden() throws Exception {
    // Given
    val version = status().path("version").asLong();

    // When
    val response = put(reader(), true, "Back soon", "Upgrade", version);

    // Then
    assertEquals(403, response.statusCode(), response.body());
    assertEquals(false, status().path("enabled").asBoolean());
  }

  @Test
  void enablingNeedsAMessage() throws Exception {
    // Given
    val version = status().path("version").asLong();

    // When
    val response = put(admin(), true, "Back soon", "  ", version);

    // Then
    assertEquals(400, response.statusCode(), response.body());
    val error = http.assertJsonBody(response, 400).path("errors").path(0);
    assertEquals("message", error.path("field").asString());
  }

  @Test
  void eachChangeWritesAnAuditRow() throws Exception {
    // Given
    val enabledBefore = auditCount(UpdateMaintenanceUseCase.ACTION_ENABLED);
    val updatedBefore = auditCount(UpdateMaintenanceUseCase.ACTION_UPDATED);
    val disabledBefore = auditCount(UpdateMaintenanceUseCase.ACTION_DISABLED);

    // When
    var current = turnOn("Back soon", "Scheduled upgrade");
    current = update(true, "Back later", "Still upgrading", current.path("version").asLong());
    update(false, "", "", current.path("version").asLong());

    // Then
    assertEquals(enabledBefore + 1, auditCount(UpdateMaintenanceUseCase.ACTION_ENABLED));
    assertEquals(updatedBefore + 1, auditCount(UpdateMaintenanceUseCase.ACTION_UPDATED));
    assertEquals(disabledBefore + 1, auditCount(UpdateMaintenanceUseCase.ACTION_DISABLED));
  }

  @Test
  void turningTheModeOffRestoresAccess() throws Exception {
    // Given
    val on = turnOn("Back soon", "Scheduled upgrade");
    assertEquals(503, http.request(port, "GET", GUARDED_PATH, reader(), null).statusCode());

    // When
    update(false, "", "", on.path("version").asLong());

    // Then
    val after = http.request(port, "GET", GUARDED_PATH, reader(), null);
    assertEquals(403, after.statusCode(), after.body());
  }

  private JsonNode turnOn(final String title, final String message) throws Exception {
    return update(true, title, message, status().path("version").asLong());
  }

  private JsonNode update(
      final boolean enabled, final String title, final String message, final long version)
      throws Exception {
    return http.assertJsonBody(put(admin(), enabled, title, message, version), 200);
  }

  private HttpResponse<String> put(
      final String bearer,
      final boolean enabled,
      final String title,
      final String message,
      final long version)
      throws Exception {
    return http.request(
        port,
        "PUT",
        PATH,
        bearer,
        Map.of("enabled", enabled, "title", title, "message", message, "expectedVersion", version));
  }

  private JsonNode status() throws Exception {
    return http.assertJsonBody(http.request(port, "GET", PATH, null, null), 200);
  }

  private int auditCount(final String action) throws Exception {
    val page =
        http.assertJsonBody(
            http.request(
                port,
                "GET",
                "/api/platform/audit-events?first=100&action=" + action,
                admin(),
                null),
            200);
    return page.path("items").size();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String reader() {
    return jwt(UUID.randomUUID().toString(), READER_ROLE);
  }
}
