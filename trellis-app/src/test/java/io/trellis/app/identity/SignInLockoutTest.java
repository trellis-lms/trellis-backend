package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;

import io.trellis.app.support.GoogleApi;
import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

/** No change of the sign-in methods, and no outage of Google, may lock everyone out. */
@SecurityTestContext
@RequiredArgsConstructor
class SignInLockoutTest {
  private static final String SETTINGS = "/api/admin/settings/auth-methods";

  @LocalServerPort private int port;

  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final TestApiClient http;
  private final IdentityApi api;
  private final GoogleApi google;
  private final AuthProviderReadiness readiness;
  // Passwords cannot be switched off through the API, so the recovery path is reached this way.
  private final JdbcClient jdbc;

  @AfterEach
  void restoreMethods() {
    // In this order: the database refuses a row with no method at all.
    passwords(true);
    google.enabled(false);
  }

  @Test
  void passwordSignInCannotBeSwitchedOff() throws Exception {
    // Given
    val admin = administrator();
    val revision = revision(admin);

    // When
    val refused = change(admin, false, true);

    // Then
    assertProblem(refused, "AUTH_PASSWORD_REQUIRED");
    assertEquals(revision, revision(admin));
  }

  @Test
  void theLastMethodCannotBeSwitchedOff() throws Exception {
    // Given
    val admin = administrator();

    // When & Then
    assertProblem(change(admin, false, false), "AUTH_LAST_METHOD_REQUIRED");
  }

  @Test
  void googleCannotBeSwitchedOnBeforeItIsConfigured() throws Exception {
    // Given
    val admin = administrator();
    doReturn(false).when(readiness).isGoogleConfigured();

    // When & Then
    assertProblem(change(admin, true, true), "AUTH_PROVIDER_NOT_CONFIGURED");
  }

  @Test
  void aGoogleConfigurationThatIsGoneLocksNobodyOut() throws Exception {
    // Given: switched on, then the configuration is removed.
    google.enabled(true);
    doReturn(false).when(readiness).isGoogleConfigured();

    // When
    val admin = administrator();
    val switchedOff = change(admin, true, false);

    // Then
    assertEquals(HttpStatus.OK.value(), switchedOff.statusCode(), switchedOff.body());
  }

  @Test
  void whilePasswordsAreOffOnlyTheRecoveryAccountSignsInWithOne() throws Exception {
    // Given
    identities.recoveryAccount();
    val ordinary = identities.nativeUser(UserStatus.ACTIVE);
    val administratorId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(administratorId);
    google.enabled(true);
    passwords(false);

    // When
    val recovery = api.login(port, SecurityTestContext.RECOVERY_EMAIL, IdentityFixtures.PASSWORD);
    val refusedUser = api.login(port, identities.email(ordinary), IdentityFixtures.PASSWORD);
    val refusedAdmin =
        api.login(port, identities.email(administratorId), IdentityFixtures.PASSWORD);

    // Then
    assertEquals(HttpStatus.OK.value(), recovery.statusCode(), recovery.body());
    assertEquals(HttpStatus.FORBIDDEN.value(), refusedUser.statusCode(), refusedUser.body());
    assertEquals(HttpStatus.FORBIDDEN.value(), refusedAdmin.statusCode(), refusedAdmin.body());
  }

  @Test
  void onlyAnAdministratorReadsOrChangesTheMethods() throws Exception {
    // Given
    val learner = http.login(port, identities.nativeUser(UserStatus.ACTIVE));

    // When & Then
    assertEquals(HttpStatus.UNAUTHORIZED.value(), read(null).statusCode());
    assertEquals(HttpStatus.UNAUTHORIZED.value(), put(null, true, false, 1).statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), read(learner).statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), put(learner, true, false, 1).statusCode());
  }

  @Test
  void signingOutOneDeviceLeavesTheOtherSignedIn() throws Exception {
    // Given
    val email = identities.email(identities.nativeUser(UserStatus.ACTIVE));
    val phone = api.tokens(api.login(port, email, IdentityFixtures.PASSWORD));
    val laptop = api.tokens(api.login(port, email, IdentityFixtures.PASSWORD));

    // When
    api.logout(port, phone.refreshToken());

    // Then
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(), api.profile(port, phone.accessToken()).statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(), api.refresh(port, phone.refreshToken()).statusCode());
    assertEquals(HttpStatus.OK.value(), api.profile(port, laptop.accessToken()).statusCode());
    assertEquals(HttpStatus.OK.value(), api.refresh(port, laptop.refreshToken()).statusCode());
  }

  private String administrator() throws Exception {
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(userId);
    return http.login(port, userId);
  }

  private void passwords(final boolean enabled) {
    jdbc.sql("UPDATE auth_method_setting SET password_enabled = :enabled")
        .param("enabled", enabled)
        .update();
  }

  private HttpResponse<String> read(final String token) throws Exception {
    return http.request(port, "GET", SETTINGS, token, null);
  }

  private long revision(final String token) throws Exception {
    final JsonNode settings = http.assertJsonBody(read(token), HttpStatus.OK.value());
    return settings.path("revision").asLong();
  }

  private HttpResponse<String> change(
      final String token, final boolean password, final boolean googleOn) throws Exception {
    return put(token, password, googleOn, revision(token));
  }

  private HttpResponse<String> put(
      final String token, final boolean password, final boolean googleOn, final long revision)
      throws Exception {
    val body =
        Map.of(
            "password", password,
            "google", googleOn,
            "expectedRevision", revision,
            "reason", "Lockout check");
    return http.request(port, "PUT", SETTINGS, token, body);
  }

  private void assertProblem(final HttpResponse<String> response, final String code) {
    val problem = http.assertJsonBody(response, HttpStatus.BAD_REQUEST.value());
    assertEquals(code, problem.path("code").asString());
  }
}
