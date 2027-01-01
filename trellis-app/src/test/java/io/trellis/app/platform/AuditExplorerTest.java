package io.trellis.app.platform;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.AuditFixtures;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.id.EntityIds;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.audit.SecurityEventRecorder.Outcome;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

@SecurityTestContext
@RequiredArgsConstructor
class AuditExplorerTest {
  @LocalServerPort private int port;
  private final TestApiClient http;
  private final AuditFixtures fixtures;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;

  @Test
  void securityFiltersCombineAndOnlyExposeSafeFields() throws Exception {
    // Given
    val correlation = UUID.randomUUID().toString();
    fixtures.security(
        "actor", correlation, SecurityAction.COURSE_ACCESS, Outcome.REJECTED, "FORBIDDEN");
    fixtures.security("other", correlation, SecurityAction.COURSE_ACCESS, Outcome.SUCCESS, null);

    // When
    val page =
        http.assertJsonBody(
            http.request(
                port,
                "GET",
                "/api/platform/security-events?actorId=actor&action=COURSE_ACCESS&outcome=REJECTED&errorCode=FORBIDDEN&correlationId="
                    + correlation,
                admin(),
                null),
            200);

    // Then
    assertEquals(1, page.path("items").size());
    assertEquals("REJECTED", page.path("items").get(0).path("outcome").asString());
    assertEquals(
        Set.of(
            "id",
            "occurredAt",
            "actorType",
            "actorId",
            "action",
            "outcome",
            "errorCode",
            "correlationId"),
        page.path("items").get(0).propertyNames());
  }

  @ParameterizedTest
  @ValueSource(strings = {"actorId", "action", "outcome", "errorCode", "correlationId"})
  void individualSecurityFiltersExcludeOtherValues(final String field) throws Exception {
    // Given
    val actor = "actor-" + UUID.randomUUID();
    val correlation = UUID.randomUUID().toString();
    fixtures.security(
        actor, correlation, SecurityAction.COURSE_ACCESS, Outcome.REJECTED, "FORBIDDEN");
    fixtures.security(
        field.equals("actorId") ? "other" : actor,
        field.equals("correlationId") ? "other" : correlation,
        field.equals("action") ? SecurityAction.ROLE_GRANT : SecurityAction.COURSE_ACCESS,
        field.equals("outcome") ? Outcome.ERROR : Outcome.REJECTED,
        field.equals("errorCode") ? "OTHER" : "FORBIDDEN");
    val value =
        switch (field) {
          case "actorId" -> actor;
          case "action" -> "COURSE_ACCESS";
          case "outcome" -> "REJECTED";
          case "errorCode" -> "FORBIDDEN";
          default -> correlation;
        };
    val scope = field.equals("actorId") ? "correlationId=" + correlation : "actorId=" + actor;

    // When
    val page =
        http.assertJsonBody(
            http.request(
                port,
                "GET",
                "/api/platform/security-events?" + scope + "&" + field + "=" + value,
                admin(),
                null),
            200);

    // Then
    assertEquals(1, page.path("items").size());
  }

  @Test
  void securityCursorPagesUseCanonicalStringIdsAndDoNotDuplicateRows() throws Exception {
    // Given
    val actor = "actor-" + UUID.randomUUID();
    for (int i = 0; i < 3; i++) {
      fixtures.security(
          actor, UUID.randomUUID().toString(), SecurityAction.COURSE_ACCESS, Outcome.SUCCESS, null);
    }
    val token = admin();
    val ids = new ArrayList<Long>();
    String cursor = null;

    // When
    for (int pageIndex = 0; pageIndex < 3; pageIndex++) {
      val suffix =
          cursor == null ? "" : "&after=" + URLEncoder.encode(cursor, StandardCharsets.UTF_8);
      val page =
          http.assertJsonBody(
              http.request(
                  port,
                  "GET",
                  "/api/platform/security-events?actorId=" + actor + "&first=1" + suffix,
                  token,
                  null),
              200);
      val id = page.path("items").get(0).path("id");
      assertTrue(id.isString(), "wire id must be a JSON string");
      ids.add(EntityIds.parse(id.asString()));
      cursor = page.path("hasNext").asBoolean() ? page.path("nextCursor").asString() : null;
    }

    // Then
    assertEquals(null, cursor);
    assertEquals(3, ids.size());
    assertEquals(3, Set.copyOf(ids).size());
    assertEquals(ids.stream().sorted().toList().reversed(), ids);
  }

  @Test
  void sessionRenewalsStayOutOfTheActivityTrailAndItsExport() throws Exception {
    // Given: a person's action between two renewals of their session.
    val aggregate = UUID.randomUUID().toString();
    for (val action : List.of("identity.refresh", "identity.login", "identity.refresh")) {
      fixtures.audit(
          AuditFixtures.AuditRow.builder()
              .occurredAt(Instant.parse("2001-01-01T00:00:00Z"))
              .actorId("actor")
              .action(action)
              .aggregateType(aggregate)
              .aggregateId("session")
              .correlationId("corr")
              .build());
    }
    val token = admin();
    val query = "?aggregateType=" + aggregate;

    // When
    val page =
        http.assertJsonBody(
            http.request(
                port, "GET", "/api/platform/audit-events" + query + "&first=1", token, null),
            200);
    val csv =
        http.request(port, "GET", "/api/platform/audit-events/export" + query, token, null).body();

    // Then: a hidden row takes no place on a page.
    assertEquals("identity.login", page.path("items").get(0).path("action").asString());
    assertFalse(page.path("hasNext").asBoolean());
    assertEquals(2, csv.lines().count());
    assertFalse(csv.contains("identity.refresh"), csv);
  }

  @Test
  void exportEscapesCsvAndRecordsTheDisclosure() throws Exception {
    // Given
    val aggregate = UUID.randomUUID().toString();
    fixtures.audit(
        AuditFixtures.AuditRow.builder()
            .occurredAt(Instant.parse("2001-01-01T00:00:00Z"))
            .actorId("actor")
            .action("=SUM(1,2)")
            .aggregateType(aggregate)
            .aggregateId("quoted\"value")
            .correlationId("corr")
            .build());
    val token = admin();

    // When
    val response =
        http.request(
            port,
            "GET",
            "/api/platform/audit-events/export?aggregateType=" + aggregate,
            token,
            null);

    // Then
    assertEquals(200, response.statusCode(), response.body());
    assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("text/csv"));
    assertEquals(
        "id,occurredAt,actorType,actorId,action,aggregateType,aggregateId,correlationId,traceId",
        response.body().lines().findFirst().orElseThrow());
    assertTrue(response.body().contains("\"'=SUM(1,2)\""));
    assertTrue(response.body().contains("\"quoted\"\"value\""));
    val trail =
        http.assertJsonBody(
            http.request(
                port,
                "GET",
                "/api/platform/audit-events?action=platform.audit.exported",
                token,
                null),
            200);
    assertFalse(trail.path("items").isEmpty());
  }

  @Test
  void exportAcceptsExactlyTenThousandRows() throws Exception {
    // Given
    val aggregate = UUID.randomUUID().toString();
    fixtures.auditRows(aggregate, 10_000);

    // When
    val response =
        http.request(
            port,
            "GET",
            "/api/platform/audit-events/export?aggregateType=" + aggregate,
            admin(),
            null);

    // Then
    assertEquals(200, response.statusCode(), response.body());
    assertEquals(10_001, response.body().lines().count());
  }

  @Test
  void overCapExportReturnsAProblemWithoutDisclosingCsvOrRecordingSuccess() throws Exception {
    // Given
    val aggregate = UUID.randomUUID().toString();
    val correlation = UUID.randomUUID().toString();
    fixtures.auditRows(aggregate, 10_001);
    val token = admin();

    // When
    val response =
        http.request(
            port,
            "GET",
            "/api/platform/audit-events/export?aggregateType=" + aggregate,
            token,
            null,
            Map.of(HttpHeaderNames.CORRELATION_ID, correlation));

    // Then
    val problem = http.assertJsonBody(response, 422);
    assertEquals("AUDIT_EXPORT_TOO_LARGE", problem.path("code").asString());
    assertTrue(
        response
            .headers()
            .firstValue("Content-Type")
            .orElseThrow()
            .contains("application/problem+json"));
    assertTrue(response.headers().firstValue("Content-Disposition").isEmpty());
    val trail =
        http.assertJsonBody(
            http.request(
                port,
                "GET",
                "/api/platform/audit-events?action=platform.audit.exported&correlationId="
                    + correlation,
                token,
                null),
            200);
    assertTrue(trail.path("items").isEmpty());
  }

  @Test
  void unprivilegedCallersCannotReadSecuritySettingsOrExport() throws Exception {
    // Given
    val reader = jwt(UUID.randomUUID().toString(), "learner");

    // When / Then
    for (val path :
        List.of(
            "/api/platform/security-events",
            "/api/platform/audit-settings",
            "/api/platform/audit-events/export")) {
      assertEquals(403, http.request(port, "GET", path, reader, null).statusCode());
    }
  }

  @Test
  void auditReadAloneDoesNotAllowExport() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAuditReader(userId);
    val token = http.login(port, userId);

    // When
    val read = http.request(port, "GET", "/api/platform/audit-events", token, null);
    val export = http.request(port, "GET", "/api/platform/audit-events/export", token, null);

    // Then
    assertEquals(200, read.statusCode());
    assertEquals(403, export.statusCode());
  }

  @Test
  void unsetRetentionKeepsHistoryAndDoesNotEnableDeletion() throws Exception {
    // When
    val view =
        http.assertJsonBody(
            http.request(port, "GET", "/api/platform/audit-settings", admin(), null), 200);
    // Then
    assertTrue(view.path("retention").isNull());
    assertFalse(view.path("purgeEnabled").asBoolean());
  }

  @Test
  void invalidTimeRangesAreRejectedForBothSearches() throws Exception {
    // Given
    val range = "?occurredFrom=2026-02-01T00:00:00Z&occurredTo=2026-01-01T00:00:00Z";

    // When / Then
    for (val path : List.of("/api/platform/audit-events", "/api/platform/security-events")) {
      assertEquals(400, http.request(port, "GET", path + range, admin(), null).statusCode());
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
  void operatorReadEndpointsRefuseWrites(final String method) throws Exception {
    // When / Then
    for (val path :
        List.of(
            "/api/platform/security-events",
            "/api/platform/audit-settings",
            "/api/platform/audit-events/export")) {
      val status = http.request(port, method, path, admin(), "{}").statusCode();
      assertTrue(Set.of(404, 405).contains(status));
    }
  }

  private String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }
}
