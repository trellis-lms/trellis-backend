package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.UserAdminApi;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

/** No administrator can sign the emergency recovery account out or suspend it. */
@SecurityTestContext
@RequiredArgsConstructor
class EmergencyAccountProtectionTest {
  private static final String REASON = "Looks shared";

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final JdbcClient jdbc; // Reads the security events, which have no repository API.

  @Test
  void itsSessionsCannotBeRevokedAndItCannotBeSuspended() throws Exception {
    // Given
    val account =
        identities.nativeUser(
            UserStatus.ACTIVE, SecurityTestContext.RECOVERY_EMAIL, "Recovery account");
    val session = identities.signIn(account);
    val adminId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(adminId);
    val admin = identities.signIn(adminId).access().raw();
    val sessionId =
        jdbc.sql("SELECT id FROM user_session WHERE user_id = :id")
            .param("id", account)
            .query(Long.class)
            .single()
            .toString();

    // When & Then
    assertProtected(api.revokeSession(port, admin, account, sessionId, key(), reason()));
    assertProtected(api.revokeSessions(port, admin, account, key(), reason()));
    assertProtected(api.suspend(port, admin, account, key(), reason()));

    // Then: it still works, and the refused tries are on record.
    assertEquals(
        HttpStatus.OK.value(), identityApi.profile(port, session.access().raw()).statusCode());
    assertEquals(
        3,
        jdbc.sql(
                "SELECT count(*) FROM security_event WHERE error_code = :code AND actor_id = :actor")
            .param("code", IdentityErrorCode.ACCOUNT_PROTECTED.code())
            .param("actor", adminId.toString())
            .query(Integer.class)
            .single());
  }

  private static void assertProtected(final HttpResponse<String> response) {
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode(), response.body());
    assertTrue(
        response.body().contains(IdentityErrorCode.ACCOUNT_PROTECTED.code()), response.body());
  }

  private static Object reason() {
    return UserAdminApi.reason(REASON);
  }

  private static String key() {
    return UUID.randomUUID().toString();
  }
}
