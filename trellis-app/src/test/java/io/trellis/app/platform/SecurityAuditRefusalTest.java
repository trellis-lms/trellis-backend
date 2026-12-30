package io.trellis.app.platform;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.AuditProbe;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.security.SecurityAction;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Who is refused an administrative call leaves a security event; everyday refusals leave none. */
@SecurityTestContext
@RequiredArgsConstructor
class SecurityAuditRefusalTest {
  private static final String EVENTS = "/api/platform/security-events";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final AuditProbe auditProbe;
  private final JdbcClient jdbc;

  @Test
  void everyRefusedAdministrativeCallLeavesASecurityEventThatCanBeSearched() throws Exception {
    // Given
    val learner = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);
    final Map<String, SecurityAction> routes = new LinkedHashMap<>();
    routes.put("/api/platform/audit-events", SecurityAction.AUDIT_ACCESS);
    routes.put(EVENTS, SecurityAction.AUDIT_ACCESS);
    routes.put("/api/platform/audit-settings", SecurityAction.AUDIT_ACCESS);
    routes.put("/api/platform/audit-events/export", SecurityAction.DATA_EXPORT);
    routes.put("/api/admin/settings/auth-methods", SecurityAction.PLATFORM_ADMIN);
    routes.put("/api/ops/read-models", SecurityAction.PLATFORM_ADMIN);
    routes.put("/api/admin/users", SecurityAction.USER_ADMIN);
    routes.put("/api/permissions", SecurityAction.ROLE_GRANT_LIST);
    routes.put("/api/video-caption-sources/usage", SecurityAction.CAPTION_SOURCE_ACCESS);
    routes.put("/api/video-caption-sources/provider-keys", SecurityAction.CAPTION_SOURCE_ACCESS);
    routes.put("/api/admin/videos/hidden", SecurityAction.VIDEO_MODERATION);
    routes.put("/api/video-caption-sources/policy", SecurityAction.WORKER_ACCESS);
    routes.put("/api/translation-providers", SecurityAction.TRANSLATION_PROVIDER_ACCESS);

    for (val route : routes.entrySet()) {
      // When
      val response = get(learner, route.getKey());

      // Then
      assertEquals(403, response.statusCode(), route.getKey() + " " + response.body());
      val event = auditProbe.securityEvent(correlationId(response));
      assertEquals(route.getValue().name(), event.get("action"), route.getKey());
      assertEquals("REJECTED", event.get("outcome"), route.getKey());
    }

    // And an operator finds them by the new values.
    val admin = jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
    for (val action : List.copyOf(routes.values())) {
      val found = get(admin, EVENTS + "?outcome=REJECTED&action=" + action.name());
      assertEquals(200, found.statusCode(), found.body());
      assertTrue(found.body().contains('"' + action.name() + '"'), found.body());
    }
  }

  @Test
  void anEverydayRefusalAndAnAllowedReadLeaveNoSecurityEvent() throws Exception {
    // Given
    val learner = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);
    val admin = jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);

    // When
    val teachersOnly = get(learner, "/api/gradebook");
    val allowed = get(admin, "/api/admin/users");
    val readModels = get(admin, "/api/ops/read-models");

    // Then
    assertEquals(403, teachersOnly.statusCode(), teachersOnly.body());
    assertEquals(200, allowed.statusCode(), allowed.body());
    assertEquals(200, readModels.statusCode(), readModels.body());
    assertEquals(List.of(), rows(correlationId(teachersOnly)));
    assertEquals(List.of(), rows(correlationId(allowed)));
  }

  private HttpResponse<String> get(final String token, final String path) throws Exception {
    return http.request(port, "GET", path, token, null);
  }

  private static String correlationId(final HttpResponse<String> response) {
    return response.headers().firstValue("X-Correlation-Id").orElseThrow();
  }

  private List<Object> rows(final String correlationId) {
    return jdbc.sql("SELECT action FROM security_event WHERE correlation_id = ?")
        .param(correlationId)
        .query((row, index) -> (Object) row.getString(1))
        .list();
  }
}
