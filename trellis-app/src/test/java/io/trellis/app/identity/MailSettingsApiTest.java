package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.IdentityRegistrationFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.DevelopmentMailServer;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobRepository;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobStatus;
import java.net.ServerSocket;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class MailSettingsApiTest {
  private static final String SETTINGS = "/api/admin/mail-settings";
  private static final String PASSWORD = "Smtp-secret-never-shown-1!";

  @LocalServerPort private int port;

  private final TestApiClient http;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final IdentityRegistrationFixtures registrations;
  private final MailWorkerFixture workers;
  private final IdentityMailJobRepository mailJobs;
  private final MailServers servers;
  private final DevelopmentMailServer developmentServer;
  private final JdbcClient jdbc; // Reads stored columns and history, which have no repository API.
  private final Clock clock;
  private final JsonMapper json;

  @AfterEach
  void removeTheStoredSetting() {
    jdbc.sql("DELETE FROM mail_setting").update();
  }

  @Test
  void onlyAnAdministratorReachesTheSettings() throws Exception {
    // Given
    val learner = token(identities.nativeUser(UserStatus.ACTIVE));

    // When, then
    assertEquals(HttpStatus.FORBIDDEN.value(), read(learner).statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), save(learner, 0, form()).statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), test(learner, form()).statusCode());
  }

  @Test
  void theSavedPasswordIsUsedAtOnceAndNeverShown() throws Exception {
    // Given
    val admin = admin();
    assertFalse(body(read(admin)).path("configured").asBoolean());

    // When
    val saved = save(admin, 0, form());

    // Then
    assertEquals(HttpStatus.OK.value(), saved.statusCode(), saved.body());
    assertTrue(body(saved).path("passwordSet").asBoolean());
    assertEquals(1, body(saved).path("version").asLong());
    assertFalse(saved.body().contains(PASSWORD));
    assertFalse(read(admin).body().contains(PASSWORD));
    assertEquals(PASSWORD, servers.current().orElseThrow().password());
    assertFalse(
        jdbc.sql("SELECT encode(password_ciphertext, 'escape') FROM mail_setting")
            .query(String.class)
            .single()
            .contains(PASSWORD));
    for (val table : new String[] {"audit_event", "security_event", "idempotency_record"}) {
      assertFalse(
          jdbc.sql("SELECT coalesce(string_agg(t::text, ''), '') FROM " + table + " t")
              .query(String.class)
              .single()
              .contains(PASSWORD),
          table);
    }
    assertTrue(audited(IdentityAuditActions.MAIL_SETTINGS_UPDATED) > 0);
    assertCode(save(admin, 0, form()), IdentityErrorCode.MAIL_SETTINGS_VERSION_MISMATCH);
  }

  @Test
  void anotherServerOrAccountNeedsThePasswordAgain() throws Exception {
    // Given
    val admin = admin();
    assertEquals(HttpStatus.OK.value(), save(admin, 0, form()).statusCode());
    val sameServer = form();
    sameServer.remove("password");
    sameServer.put("fromName", "Another name");

    // When, then
    val renamed = save(admin, 1, sameServer);
    assertEquals(HttpStatus.OK.value(), renamed.statusCode(), renamed.body());
    assertEquals(PASSWORD, servers.current().orElseThrow().password());
    for (val change :
        Map.<String, Object>of(
                "host", "127.0.0.1", "port", 2525, "security", "TLS", "username", "other")
            .entrySet()) {
      val moved = new HashMap<>(sameServer);
      moved.put(change.getKey(), change.getValue());
      assertCode(save(admin, 2, moved), IdentityErrorCode.MAIL_PASSWORD_REQUIRED);
      assertCode(test(admin, moved), IdentityErrorCode.MAIL_PASSWORD_REQUIRED);
    }
  }

  @Test
  void aTestIsRecordedForTheStoredSettingOnly() throws Exception {
    // Given
    val admin = admin();
    val stored = form();
    try (val closed = new ServerSocket(0)) {
      stored.put("port", closed.getLocalPort());
    }
    assertEquals(HttpStatus.OK.value(), save(admin, 0, stored).statusCode());
    val other = new HashMap<>(stored);
    other.put("fromName", "Not saved");

    // When
    val unsaved = test(admin, other);

    // Then
    assertEquals("CANNOT_CONNECT", body(unsaved).path("outcome").asString(), unsaved.body());
    assertTrue(body(read(admin)).path("lastTestAt").isNull());

    // When
    test(admin, stored);

    // Then
    assertEquals("CANNOT_CONNECT", body(read(admin)).path("lastTestOutcome").asString());
    assertTrue(audited(IdentityAuditActions.MAIL_SETTINGS_TESTED) > 0);
  }

  @Test
  void withoutAMailServerSignUpSaysSoForEveryAddressAndSignInStillWorks() throws Exception {
    // Given
    val known = identities.nativeUser(UserStatus.ACTIVE);
    val queued = registrations.pendingAccount().mailJobId();
    doReturn(Optional.empty()).when(developmentServer).server();
    val delivery = mock(IdentityMailDelivery.class);

    // When, then: an address's mail quota is one a minute, so each call takes its own.
    assertCode(
        identityApi.forgotPassword(port, identities.email(known)),
        IdentityErrorCode.MAIL_NOT_AVAILABLE);
    assertCode(
        identityApi.forgotPassword(port, newAddress()), IdentityErrorCode.MAIL_NOT_AVAILABLE);
    assertCode(
        identityApi.resendVerification(port, newAddress()), IdentityErrorCode.MAIL_NOT_AVAILABLE);
    for (val address : new String[] {identities.email(known), newAddress()}) {
      assertCode(
          identityApi.register(port, registration(address)), IdentityErrorCode.MAIL_NOT_AVAILABLE);
    }
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.login(port, identities.email(known), IdentityFixtures.PASSWORD).statusCode());
    assertFalse(appConfig().path("mailAvailable").asBoolean());
    workers.at(clock.instant().plusSeconds(1), delivery).tick();
    verifyNoInteractions(delivery);
    val waiting = mailJobs.findById(queued).orElseThrow();
    assertEquals(IdentityMailJobStatus.PENDING, waiting.getStatus());
    assertEquals(0, waiting.getAttempts());

    // When the administrator sets mail up
    assertEquals(HttpStatus.OK.value(), save(admin(), 0, form()).statusCode());

    // Then
    assertTrue(appConfig().path("mailAvailable").asBoolean());
    assertEquals(
        HttpStatus.ACCEPTED.value(),
        identityApi.register(port, registration(newAddress())).statusCode());
    mailJobs.deleteById(queued);
  }

  private static Map<String, Object> form() {
    return new HashMap<>(
        Map.of(
            "host", "localhost",
            "port", 587,
            "security", "STARTTLS",
            "username", "mailer",
            "password", PASSWORD,
            "fromName", "Trellis",
            "fromAddress", "no-reply@example.test"));
  }

  private static IdentityApi.Registration registration(final String email) {
    return new IdentityApi.Registration(email, IdentityFixtures.PASSWORD, "Mail settings");
  }

  private static String newAddress() {
    return UUID.randomUUID() + "@example.test";
  }

  private String admin() throws Exception {
    val user = identities.nativeUser(UserStatus.ACTIVE);
    jdbc.sql(
            "INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by) "
                + "SELECT :id, id, '*', '*', CURRENT_TIMESTAMP, 'test' FROM role "
                + "WHERE tenant_id IS NULL AND name = :role")
        .param("id", user)
        .param("role", RoleFixtures.ADMINISTRATOR_ROLE)
        .update();
    return token(user);
  }

  private String token(final Long user) {
    return identities.signIn(user).access().raw();
  }

  private HttpResponse<String> read(final String bearer) throws Exception {
    return http.request(port, "GET", SETTINGS, bearer, null);
  }

  private HttpResponse<String> save(
      final String bearer, final long version, final Map<String, Object> form) throws Exception {
    return http.request(
        port, "PUT", SETTINGS, bearer, form, Map.of(HttpHeaders.IF_MATCH, "\"" + version + "\""));
  }

  private HttpResponse<String> test(final String bearer, final Map<String, Object> form)
      throws Exception {
    return http.request(port, "POST", SETTINGS + "/test", bearer, form);
  }

  private JsonNode appConfig() throws Exception {
    return body(http.request(port, "GET", "/api/app-config", null, null));
  }

  private int audited(final String action) {
    return jdbc.sql("SELECT count(*) FROM audit_event WHERE action = :action")
        .param("action", action)
        .query(Integer.class)
        .single();
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private void assertCode(final HttpResponse<String> response, final IdentityErrorCode code) {
    assertEquals(code.name(), body(response).path("code").asString(), response.body());
  }
}
