package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.UserAdminApi;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.FirstAccountProvisioning;
import io.trellis.identity.api.FirstAccountProvisioning.Outcome;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.PasswordResetCodes;
import io.trellis.identity.application.usecase.authentication.LoginUseCase;
import io.trellis.identity.application.usecase.password.ResetPasswordUseCase;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class AdminSetPasswordTest {
  private static final String REASON = "Locked out, asked in person";
  private static final String TEMPORARY = "Temporary-password-1!";
  private static final String CHOSEN = "Chosen-password-2!";

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final MailWorkerFixture workers;
  private final PasswordResetCodes resetCodes;
  private final UserRepository users;
  private final ResetPasswordUseCase resetPassword;
  private final FirstAccountProvisioning provisioning;
  private final LoginUseCase signIn;
  private final JdbcClient jdbc; // Reads the history tables, which have no repository API.
  private final Clock clock;
  private final JsonMapper json;

  @Test
  void aTemporaryPasswordEndsSessionsAndOpensNoneUntilReplaced() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val email = identities.email(user);
    // Signed in without the endpoint: the sign-in quota of this address is five a minute.
    val session =
        signIn
            .execute(
                IdentityFixtures.context(),
                email,
                IdentityFixtures.PASSWORD,
                SessionClientMetadata.of(null, null))
            .tokens();
    resetCode(user);

    // When
    val response = api.setPassword(port, admin(), user, key(), TEMPORARY, REASON);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(0, body(response).path("activeSessionCount").asInt());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        identityApi.profile(port, session.accessToken()).statusCode());
    assertEquals(
        0,
        count("user_action_token", user, "token_type = 'RESET_PASSWORD' AND consumed_at IS NULL"));
    assertEquals(1, count("user_admin_action", user, "action = 'PASSWORD_SET'"));
    assertEquals(1, audited(user, IdentityAuditActions.USER_PASSWORD_SET));
    assertFalse(
        jdbc.sql("SELECT coalesce(string_agg(response, ''), '') FROM idempotency_record")
            .query(String.class)
            .single()
            .contains(TEMPORARY));

    val delivery = mock(IdentityMailDelivery.class);
    workers.at(clock.instant(), delivery).tick();
    verify(delivery).sendPasswordSetNotice(eq(email), anyString(), anyString(), any());

    assertCode(
        identityApi.login(port, email, IdentityFixtures.PASSWORD),
        IdentityErrorCode.INVALID_CREDENTIALS);
    assertCode(
        identityApi.login(port, email, TEMPORARY), IdentityErrorCode.PASSWORD_CHANGE_REQUIRED);
    assertCode(
        identityApi.temporaryPassword(port, email, TEMPORARY, TEMPORARY),
        IdentityErrorCode.PASSWORD_UNCHANGED);
    assertEquals(0, count("user_session", user, "revoked_at IS NULL"));

    val replaced = identityApi.temporaryPassword(port, email, TEMPORARY, CHOSEN);
    assertEquals(HttpStatus.OK.value(), replaced.statusCode(), replaced.body());
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.profile(port, identityApi.tokens(replaced).accessToken()).statusCode());
    assertEquals(1, audited(user, IdentityAuditActions.PASSWORD_REPLACED));
    assertEquals(HttpStatus.OK.value(), identityApi.login(port, email, CHOSEN).statusCode());
  }

  @Test
  void aPasswordResetAlsoClearsTheMarker() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val email = identities.email(user);
    assertEquals(
        HttpStatus.OK.value(),
        api.setPassword(port, admin(), user, key(), TEMPORARY, REASON).statusCode());

    // When
    resetPassword.execute(RequestContext.system("test", clock), email, resetCode(user), CHOSEN);

    // Then
    assertEquals(HttpStatus.OK.value(), identityApi.login(port, email, CHOSEN).statusCode());
  }

  @Test
  void refusesAccountsItMustNotTouch() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val pending = identities.nativeUser(UserStatus.PENDING_VERIFICATION);
    val suspended = identities.nativeUser(UserStatus.DISABLED);

    // When, then
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.setPassword(
                port,
                jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE),
                user,
                key(),
                TEMPORARY,
                REASON)
            .statusCode());
    assertCode(
        api.setPassword(port, admin(), identities.serviceUser(), key(), TEMPORARY, REASON),
        IdentityErrorCode.PASSWORD_NOT_SUPPORTED);
    assertCode(
        api.setPassword(port, admin(), identities.recoveryAccount(), key(), TEMPORARY, REASON),
        IdentityErrorCode.ACCOUNT_PROTECTED);
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.setPassword(port, admin(), user, key(), "short", REASON).statusCode());
    assertEquals(
        HttpStatus.OK.value(),
        api.setPassword(port, admin(), pending, key(), TEMPORARY, REASON).statusCode());
    assertEquals(
        HttpStatus.OK.value(),
        api.setPassword(port, admin(), suspended, key(), TEMPORARY, REASON).statusCode());
    assertEquals("PENDING_VERIFICATION", status(pending));
    assertEquals("DISABLED", status(suspended));
  }

  @Test
  void anAdministratorCannotSetTheirOwnPassword() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    jdbc.sql(
            "INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by) "
                + "SELECT :id, id, '*', '*', CURRENT_TIMESTAMP, 'test' FROM role "
                + "WHERE tenant_id IS NULL AND name = 'platform-admin'")
        .param("id", user)
        .update();
    val tokens =
        identityApi.tokens(
            identityApi.login(port, identities.email(user), IdentityFixtures.PASSWORD));

    // When, then
    assertCode(
        api.setPassword(port, tokens.accessToken(), user, key(), TEMPORARY, REASON),
        IdentityErrorCode.SELF_PASSWORD_SET);
  }

  @Test
  void aFirstAccountIsCreatedOnceAndNeverChanged() throws Exception {
    // Given
    val email = EmailAddress.of(UUID.randomUUID() + "@example.test");
    val context = RequestContext.system("test", clock);

    // When, then
    assertEquals(
        Outcome.PASSWORD_REFUSED,
        provisioning.create(context, email.value(), "", List.of("instructor")));
    assertEquals(
        Outcome.CREATED,
        provisioning.create(context, email.value(), TEMPORARY, List.of("instructor")));
    assertEquals(
        Outcome.ALREADY_EXISTS,
        provisioning.create(context, email.value(), CHOSEN, List.of("platform-admin")));

    val user =
        jdbc.sql("SELECT id FROM users WHERE email = :email AND email_verified_at IS NOT NULL")
            .param("email", email.value())
            .query(Long.class)
            .single();
    assertEquals(1, count("role_grant", user, "true"));
    assertEquals(1, audited(user, IdentityAuditActions.FIRST_ACCOUNT_CREATED));
    assertCode(
        identityApi.login(port, email.value(), TEMPORARY),
        IdentityErrorCode.PASSWORD_CHANGE_REQUIRED);
    assertCode(
        identityApi.login(port, email.value(), CHOSEN), IdentityErrorCode.INVALID_CREDENTIALS);
  }

  private String resetCode(final Long user) {
    return identities
        .tx()
        .execute(
            tx ->
                resetCodes.issue(
                    users.userById(user).orElseThrow(), Duration.ofMinutes(10), clock.instant()));
  }

  private void assertCode(final HttpResponse<String> response, final IdentityErrorCode code) {
    assertTrue(response.body().contains(code.code()), response.body());
  }

  private int count(final String table, final Long user, final String condition) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE user_id = :id AND " + condition)
        .param("id", user)
        .query(Integer.class)
        .single();
  }

  private int audited(final Long user, final String action) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_event WHERE aggregate_id = :id AND action = :action")
        .param("id", user.toString())
        .param("action", action)
        .query(Integer.class)
        .single();
  }

  private String status(final Long user) {
    return jdbc.sql("SELECT status FROM users WHERE id = :id")
        .param("id", user)
        .query(String.class)
        .single();
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String key() {
    return UUID.randomUUID().toString();
  }
}
