package io.trellis.app.platform;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.platform.application.usecase.seo.UpdateSeoSettingsUseCase;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class SeoSettingsTest {
  private static final String PUBLIC_PATH = "/api/platform/seo";
  private static final String SETTINGS_PATH = "/api/platform/seo/settings";
  private static final String MAINTENANCE_PATH = "/api/platform/maintenance";

  @LocalServerPort private int port;
  private final TestApiClient http;

  @AfterEach
  void restoreDefaults() throws Exception {
    // The singleton rows are shared by every test in the context.
    val maintenance = publicRead(MAINTENANCE_PATH);
    if (maintenance.path("enabled").asBoolean()) {
      maintenance(false, "", maintenance.path("version").asLong());
    }
    assertEquals(200, put(admin(), "", true, version()).statusCode());
  }

  @Test
  void aSavedSettingIsReadByAnonymousVisitorsAtOnce() throws Exception {
    // Given
    publicRead(PUBLIC_PATH);

    // When
    val saved =
        put(
            admin(),
            "<meta name=\"google-site-verification\" content=\"XYZ\" />",
            false,
            version());
    val view = publicRead(PUBLIC_PATH);

    // Then
    assertEquals(200, saved.statusCode(), saved.body());
    assertEquals("XYZ", view.path("googleSiteVerification").asString());
    assertFalse(view.path("indexingAllowed").asBoolean());
    assertEquals("Trang chủ", view.path("locales").path("vi").path("title").asString());
    assertEquals(
        "facebook-domain-verification", view.path("extraMetaTags").path(0).path("key").asString());
    assertTrue(view.path("updatedBy").isMissingNode(), "the editor must not be exposed");
    assertTrue(view.path("version").isMissingNode());
  }

  @Test
  void thePublicReadStaysOpenDuringMaintenance() throws Exception {
    // Given
    maintenance(true, "Upgrade", publicRead(MAINTENANCE_PATH).path("version").asLong());

    // When
    val response = http.request(port, "GET", PUBLIC_PATH, null, null);

    // Then
    assertEquals(200, response.statusCode(), response.body());
    assertTrue(response.headers().firstValue("Cache-Control").orElse("").contains("public"));
  }

  @Test
  void onlyAnAdministratorReadsAndWritesTheSettings() throws Exception {
    // Given
    val version = version();

    // When
    val anonymous = http.request(port, "GET", SETTINGS_PATH, null, null);
    val read = http.request(port, "GET", SETTINGS_PATH, reader(), null);
    val write = put(reader(), "XYZ", true, version);

    // Then
    assertEquals(401, anonymous.statusCode(), anonymous.body());
    assertEquals(403, read.statusCode(), read.body());
    assertEquals(403, write.statusCode(), write.body());
    assertEquals(version, version());
  }

  @Test
  void aStaleVersionIsAConflict() throws Exception {
    // Given
    val version = version();
    assertEquals(200, put(admin(), "first", true, version).statusCode());

    // When
    val stale = put(admin(), "second", true, version);

    // Then
    assertEquals("SEO_SETTINGS_CONFLICT", http.assertJsonBody(stale, 409).path("code").asString());
    assertEquals("first", publicRead(PUBLIC_PATH).path("googleSiteVerification").asString());
  }

  @Test
  void aRejectedValueNamesItsFieldAndChangesNothing() throws Exception {
    // Given
    val version = version();

    // When
    val response = put(admin(), "not a code", true, version);

    // Then
    val error = http.assertJsonBody(response, 400).path("errors").path(0);
    assertEquals("googleSiteVerification", error.path("field").asString());
    assertEquals(version, version());
  }

  @Test
  void anUpdateWritesAnAuditRow() throws Exception {
    // Given
    val before = auditCount();

    // When
    assertEquals(200, put(admin(), "XYZ", true, version()).statusCode());

    // Then
    assertEquals(before + 1, auditCount());
  }

  private long version() throws Exception {
    return http.assertJsonBody(http.request(port, "GET", SETTINGS_PATH, admin(), null), 200)
        .path("version")
        .asLong();
  }

  private JsonNode publicRead(final String path) throws Exception {
    return http.assertJsonBody(http.request(port, "GET", path, null, null), 200);
  }

  private HttpResponse<String> put(
      final String bearer, final String google, final boolean indexingAllowed, final long version)
      throws Exception {
    val blank = Map.of("title", "", "description", "");
    val tags =
        List.of(
            Map.of("attribute", "NAME", "key", "facebook-domain-verification", "content", "abc"));
    val body =
        Map.of(
            "googleSiteVerification",
            google,
            "bingSiteVerification",
            "",
            "extraMetaTags",
            tags,
            "indexingAllowed",
            indexingAllowed,
            "locales",
            Map.of("vi", Map.of("title", "Trang chủ", "description", ""), "en", blank, "zh", blank),
            "defaultShareImageUrl",
            "https://example.test/share.png",
            "expectedVersion",
            version);
    return http.request(port, "PUT", SETTINGS_PATH, bearer, body);
  }

  private void maintenance(final boolean enabled, final String message, final long version)
      throws Exception {
    val body =
        Map.of("enabled", enabled, "title", "", "message", message, "expectedVersion", version);
    assertEquals(200, http.request(port, "PUT", MAINTENANCE_PATH, admin(), body).statusCode());
  }

  private int auditCount() throws Exception {
    val path =
        "/api/platform/audit-events?first=100&action=" + UpdateSeoSettingsUseCase.ACTION_UPDATED;
    return http.assertJsonBody(http.request(port, "GET", path, admin(), null), 200)
        .path("items")
        .size();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String reader() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);
  }
}
