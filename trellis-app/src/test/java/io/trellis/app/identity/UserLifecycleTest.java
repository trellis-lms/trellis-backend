package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.trellis.app.support.AuditProbe;
import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.UserAdminApi;
import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.domain.preview.PreviewSession;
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
class UserLifecycleTest {
  private static final String REASON = "Reported by the account owner";
  private static final String USER_AGGREGATE = "User";
  private static final String SESSION_AGGREGATE = "UserSession";
  private static final long MISSING_ID = 9_000_000_000_000L;

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final AuditProbe auditProbe;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final PreviewSessionRepository previews;
  private final JdbcClient jdbc; // Reads the history tables, which have no repository API.
  private final Clock clock;
  private final JsonMapper json;

  @Test
  void suspendEndsEverySessionAndRejectsTheOldBearerLoginAndRefresh() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val first = signIn(user);
    val second = signIn(user);

    // When
    val response = api.suspend(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("DISABLED", body(response).path("status").asString());
    assertEquals(0, body(response).path("activeSessionCount").asInt());
    for (val tokens : List.of(first, second)) {
      assertEquals(
          HttpStatus.UNAUTHORIZED.value(),
          identityApi.profile(port, tokens.accessToken()).statusCode());
      assertNotEquals(
          HttpStatus.OK.value(), identityApi.refresh(port, tokens.refreshToken()).statusCode());
    }
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        identityApi.login(port, identities.email(user), IdentityFixtures.PASSWORD).statusCode());
    assertEquals(
        List.of("ACCOUNT_DISABLED", "ACCOUNT_DISABLED"),
        jdbc.sql(
                "SELECT end_reason FROM user_session_history WHERE user_id = :id ORDER BY session_id")
            .param("id", user)
            .query(String.class)
            .list());
  }

  @Test
  void suspendRejectsAnExternalPrincipal() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val user = identities.externalUser(subject);
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.profile(port, jwt(subject, null)).statusCode(),
        "fixture token must authenticate before the suspension");

    // When
    val response = api.suspend(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        identityApi.profile(port, jwt(subject, null)).statusCode());
  }

  @Test
  void suspendEndsActivePreviews() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val now = clock.instant();
    identities
        .tx()
        .executeWithoutResult(
            tx ->
                previews.create(
                    PreviewSession.start(
                        user,
                        null,
                        PreviewAudience.LEARNER,
                        "course",
                        "1",
                        PreviewContentVersion.PUBLISHED,
                        now,
                        Duration.ofMinutes(30))));
    assertEquals(1, previews.countActive(user, now));

    // When
    val response = api.suspend(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(0, previews.countActive(user, clock.instant()));
  }

  @Test
  void restoreReturnsAVerifiedAccountToActiveAndItSignsInAgain() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    assertEquals(
        HttpStatus.OK.value(),
        api.suspend(port, admin(), user, key(), UserAdminApi.reason(REASON)).statusCode());

    // When
    val response = api.restore(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("ACTIVE", body(response).path("status").asString());
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.login(port, identities.email(user), IdentityFixtures.PASSWORD).statusCode());
  }

  @Test
  void restoreReturnsAnUnverifiedAccountToPendingVerification() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.DISABLED);

    // When
    val response = api.restore(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("PENDING_VERIFICATION", body(response).path("status").asString());
  }

  @Test
  void aTransitionThatChangesNothingIsAConflict() throws Exception {
    // Given
    val active = identities.nativeUser(UserStatus.ACTIVE);
    val disabled = identities.nativeUser(UserStatus.DISABLED);

    // When
    val restoreActive = api.restore(port, admin(), active, key(), UserAdminApi.reason(REASON));
    val suspendDisabled = api.suspend(port, admin(), disabled, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), restoreActive.statusCode());
    assertEquals(IdentityErrorCode.USER_NOT_DISABLED.code(), code(restoreActive));
    assertEquals(HttpStatus.CONFLICT.value(), suspendDisabled.statusCode());
    assertEquals(IdentityErrorCode.USER_ALREADY_DISABLED.code(), code(suspendDisabled));
  }

  @Test
  void anAdministratorCannotSuspendOwnAccount() throws Exception {
    // Given
    val session = identities.session(UserStatus.ACTIVE);
    roles.globalAdministrator(session.userId());
    val own = session.access().raw();

    // When
    val response = api.suspend(port, own, session.userId(), key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals(IdentityErrorCode.SELF_SUSPEND.code(), code(response));
    assertEquals(HttpStatus.OK.value(), identityApi.profile(port, own).statusCode());
  }

  @Test
  void suspendingAnUnknownAccountIsNotFound() throws Exception {
    // When
    val response = api.suspend(port, admin(), MISSING_ID, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
  }

  @Test
  void revokingOneSessionEndsOnlyThatSession() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val first = signIn(user);
    val second = signIn(user);
    val firstId = sessionIds(user).getLast();

    // When
    val response =
        api.revokeSession(port, admin(), user, firstId, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode(), response.body());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        identityApi.profile(port, first.accessToken()).statusCode());
    assertEquals(
        HttpStatus.OK.value(), identityApi.profile(port, second.accessToken()).statusCode());
    assertEquals("ADMIN_REVOKED", endReasonOf(user, firstId));
  }

  @Test
  void revokingASessionAgainChangesNothingAndIsNotAnError() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    signIn(user);
    val sessionId = sessionIds(user).getFirst();
    assertEquals(
        HttpStatus.NO_CONTENT.value(),
        api.revokeSession(port, admin(), user, sessionId, key(), UserAdminApi.reason(REASON))
            .statusCode());

    // When
    val response =
        api.revokeSession(port, admin(), user, sessionId, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode());
    assertEquals(1, actionRows(user, "SESSION_REVOKED"));
  }

  @Test
  void aSessionOfAnotherUserIsNotFound() throws Exception {
    // Given
    val owner = identities.nativeUser(UserStatus.ACTIVE);
    val other = identities.nativeUser(UserStatus.ACTIVE);
    val tokens = signIn(owner);
    val ownerSession = sessionIds(owner).getFirst();

    // When
    val response =
        api.revokeSession(port, admin(), other, ownerSession, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    assertEquals(
        HttpStatus.OK.value(), identityApi.profile(port, tokens.accessToken()).statusCode());
  }

  @Test
  void revokingAllSessionsKeepsTheAccountActive() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val first = signIn(user);
    val second = signIn(user);

    // When
    val response = api.revokeSessions(port, admin(), user, key(), UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(2, body(response).path("revokedCount").asInt());
    for (val tokens : List.of(first, second)) {
      assertEquals(
          HttpStatus.UNAUTHORIZED.value(),
          identityApi.profile(port, tokens.accessToken()).statusCode());
    }
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.login(port, identities.email(user), IdentityFixtures.PASSWORD).statusCode());
    assertEquals(
        HttpStatus.NOT_FOUND.value(),
        api.revokeSessions(port, admin(), MISSING_ID, key(), UserAdminApi.reason(REASON))
            .statusCode());
  }

  @Test
  void aMissingBlankOrOversizedReasonIsABadRequest() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);

    // When & Then
    for (val body :
        List.<Object>of("{}", UserAdminApi.reason(" "), UserAdminApi.reason("x".repeat(501)))) {
      assertEquals(
          HttpStatus.BAD_REQUEST.value(),
          api.suspend(port, admin(), user, key(), body).statusCode());
    }
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.revokeSessions(port, admin(), user, key(), "{}").statusCode());
    assertEquals("ACTIVE", status(user));
  }

  @Test
  void writesNeedUserManageAndReadsNeedUserRead() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val auditorRole = "auditor-" + UUID.randomUUID().toString().substring(0, 8);
    auditorRoleWith(auditorRole, IdentityPermissions.USER_READ);
    val auditor = jwt(UUID.randomUUID().toString(), auditorRole);
    val reader = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);

    // When & Then
    assertEquals(HttpStatus.OK.value(), api.detail(port, auditor, user).statusCode());
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.suspend(port, auditor, user, key(), UserAdminApi.reason(REASON)).statusCode());
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.restore(port, auditor, user, key(), UserAdminApi.reason(REASON)).statusCode());
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.revokeSessions(port, auditor, user, key(), UserAdminApi.reason(REASON)).statusCode());
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.revokeSession(port, auditor, user, "1", key(), UserAdminApi.reason(REASON))
            .statusCode());
    assertEquals(
        HttpStatus.FORBIDDEN.value(),
        api.suspend(port, reader, user, key(), UserAdminApi.reason(REASON)).statusCode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        api.suspend(port, null, user, key(), UserAdminApi.reason(REASON)).statusCode());
    assertEquals("ACTIVE", status(user));
  }

  @Test
  void everyRefusedActionLeavesASecurityEventAndNoAuditRow() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val reader = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);

    // When
    val refused =
        List.of(
            api.suspend(port, reader, user, key(), UserAdminApi.reason(REASON)),
            api.restore(port, reader, user, key(), UserAdminApi.reason(REASON)),
            api.revokeSessions(port, reader, user, key(), UserAdminApi.reason(REASON)),
            api.revokeSession(port, reader, user, "1", key(), UserAdminApi.reason(REASON)));

    // Then
    for (val response : refused) {
      assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode(), response.body());
      val event =
          auditProbe.securityEvent(response.headers().firstValue("X-Correlation-Id").orElseThrow());
      assertEquals(SecurityAction.USER_ADMIN.name(), event.get("action"));
      assertEquals("REJECTED", event.get("outcome"));
      assertFalse(event.values().stream().map(String::valueOf).anyMatch(REASON::equals));
    }
    assertEquals(List.of(), auditActions(USER_AGGREGATE, user.toString()));
  }

  @Test
  void everyActionWritesAnAuditRowAndAHistoryRowWithItsReason() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    signIn(user);
    val sessionId = sessionIds(user).getFirst();

    // When
    api.revokeSession(port, admin(), user, sessionId, key(), UserAdminApi.reason("Lost laptop"));
    api.suspend(port, admin(), user, key(), UserAdminApi.reason("Policy breach"));
    api.restore(port, admin(), user, key(), UserAdminApi.reason("Appeal accepted"));
    api.revokeSessions(port, admin(), user, key(), UserAdminApi.reason("Rotation"));

    // Then
    assertEquals(
        List.of(
            IdentityAuditActions.USER_SUSPENDED,
            IdentityAuditActions.USER_RESTORED,
            IdentityAuditActions.SESSIONS_REVOKED),
        auditActions(USER_AGGREGATE, user.toString()));
    assertEquals(
        List.of(IdentityAuditActions.SESSION_REVOKED), auditActions(SESSION_AGGREGATE, sessionId));
    assertEquals(
        List.of(
            "SESSION_REVOKED:Lost laptop", "SUSPENDED:Policy breach", "RESTORED:Appeal accepted"),
        jdbc.sql(
                "SELECT action || ':' || reason FROM user_admin_action WHERE user_id = :id ORDER BY id")
            .param("id", user)
            .query(String.class)
            .list());
  }

  @Test
  void repeatingARequestWithTheSameKeyReplaysItWithoutASecondAction() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val admin = admin();
    val key = key();
    val first = api.suspend(port, admin, user, key, UserAdminApi.reason(REASON));

    // When
    val replay = api.suspend(port, admin, user, key, UserAdminApi.reason(REASON));

    // Then
    assertEquals(HttpStatus.OK.value(), first.statusCode());
    assertEquals(HttpStatus.OK.value(), replay.statusCode());
    assertEquals(first.body(), replay.body());
    assertEquals(1, actionRows(user, "SUSPENDED"));
    assertEquals(
        1,
        auditActions(USER_AGGREGATE, user.toString()).stream()
            .filter(IdentityAuditActions.USER_SUSPENDED::equals)
            .count());
  }

  private AuthTokens signIn(final Long user) throws Exception {
    val response = identityApi.login(port, identities.email(user), IdentityFixtures.PASSWORD);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), "session fixture must sign in");
    return identityApi.tokens(response);
  }

  /** Session ids of the user from the admin API, newest first. */
  private List<String> sessionIds(final Long user) throws Exception {
    return body(api.sessions(port, admin(), user, ""))
        .path("items")
        .valueStream()
        .map(item -> item.path("id").asString())
        .toList();
  }

  private String endReasonOf(final Long user, final String sessionId) throws Exception {
    return body(api.sessions(port, admin(), user, ""))
        .path("items")
        .valueStream()
        .filter(item -> sessionId.equals(item.path("id").asString()))
        .findFirst()
        .orElseThrow()
        .path("endReason")
        .asString();
  }

  private String status(final Long user) {
    return jdbc.sql("SELECT status FROM users WHERE id = :id")
        .param("id", user)
        .query(String.class)
        .single();
  }

  private int actionRows(final Long user, final String action) {
    return jdbc.sql(
            "SELECT count(*) FROM user_admin_action WHERE user_id = :id AND action = :action")
        .param("id", user)
        .param("action", action)
        .query(Integer.class)
        .single();
  }

  private List<String> auditActions(final String aggregateType, final String aggregateId) {
    return jdbc.sql(
            "SELECT action FROM audit_event WHERE aggregate_type = :type AND aggregate_id = :id ORDER BY id")
        .param("type", aggregateType)
        .param("id", aggregateId)
        .query(String.class)
        .list();
  }

  private void auditorRoleWith(final String name, final String permission) {
    jdbc.sql(
            "INSERT INTO role(tenant_id, name, created_at) VALUES (NULL, :name, CURRENT_TIMESTAMP)")
        .param("name", name)
        .update();
    jdbc.sql(
            "INSERT INTO role_permission(role_id, permission) SELECT id, :permission FROM role WHERE name = :name AND tenant_id IS NULL")
        .param("permission", permission)
        .param("name", name)
        .update();
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private String code(final HttpResponse<String> response) {
    return body(response).path("code").asString();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String key() {
    return UUID.randomUUID().toString();
  }
}
