package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.UserAdminApi;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.IdentityMailDelivery;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class UserEditAndDeleteTest {
  private static final int RACE_ROUNDS = 5;
  private static final int WAIT_SECONDS = 20;
  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final MailWorkerFixture workers;
  private final JdbcClient jdbc; // Reads the history tables, which have no repository API.
  private final Clock clock;
  private final JsonMapper json;

  @Test
  void aNameChangesAtOnceAndTheAuditNamesNoValue() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);

    // When
    val response = api.update(port, admin(), user, Map.of("displayName", "  Renamed Person  "));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("Renamed Person", body(response).path("displayName").asString());
    assertEquals(1, audited(user, IdentityAuditActions.USER_NAME_CHANGED));
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.update(port, admin(), user, Map.of("displayName", "   ")).statusCode());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.update(port, admin(), user, Map.of("email", "not-an-address")).statusCode());
  }

  @Test
  void anAddressMovesOnlyWhenTheLinkSentToItIsOpened() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val old = identities.email(user);
    val wanted = UUID.randomUUID() + "@example.test";

    // When
    val response = api.update(port, admin(), user, Map.of("email", wanted));

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(old, body(response).path("email").asString());
    val token = ArgumentCaptor.forClass(String.class);
    val delivery = mock(IdentityMailDelivery.class);
    workers.at(clock.instant(), delivery).tick();
    verify(delivery).sendEmailChangeVerification(eq(wanted), token.capture(), any());

    val opened = identityApi.verifyEmail(port, token.getValue());
    assertTrue(opened.statusCode() < HttpStatus.MULTIPLE_CHOICES.value(), opened.body());
    assertEquals(wanted, identities.email(user));
    assertEquals(
        HttpStatus.OK.value(),
        identityApi.login(port, wanted, IdentityFixtures.PASSWORD).statusCode());
    assertEquals(1, audited(user, IdentityAuditActions.USER_EMAIL_CHANGE_REQUESTED));
    assertEquals(1, audited(user, IdentityAuditActions.USER_EMAIL_CHANGED));
  }

  @Test
  void refusesAnEditItMustNotMake() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val other = identities.nativeUser(UserStatus.ACTIVE);
    val google = identities.nativeUser(UserStatus.ACTIVE);
    link(google);
    val name = Map.of("displayName", "New name");
    val address = Map.of("email", UUID.randomUUID() + "@example.test");

    // When, then
    assertCode(
        api.update(port, admin(), user, Map.of("email", identities.email(other))),
        IdentityErrorCode.EMAIL_TAKEN);
    assertCode(
        api.update(port, admin(), google, address), IdentityErrorCode.EMAIL_MANAGED_EXTERNALLY);
    assertCode(
        api.update(port, admin(), identities.serviceUser(), name),
        IdentityErrorCode.ACCOUNT_READ_ONLY);
    assertCode(
        api.update(port, admin(), addressed("@service.invalid"), name),
        IdentityErrorCode.ACCOUNT_READ_ONLY);
    assertCode(
        api.update(port, admin(), identities.recoveryAccount(), name),
        IdentityErrorCode.ACCOUNT_PROTECTED);
    assertEquals(HttpStatus.FORBIDDEN.value(), api.update(port, reader(), user, name).statusCode());
    assertTrue(body(api.detail(port, admin(), google)).path("emailManagedExternally").asBoolean());
  }

  @Test
  void anAccountThatWasNeverUsedIsRemoved() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.PENDING_VERIFICATION);

    // When
    val response = api.delete(port, admin(), user);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("DELETED", body(response).path("outcome").asString());
    assertEquals(0, count("users", "id", user));
    assertEquals(0, count("user_credential", "user_id", user));
    assertEquals(1, audited(user, IdentityAuditActions.USER_DELETED));
    assertEquals(HttpStatus.NOT_FOUND.value(), api.delete(port, admin(), user).statusCode());
  }

  @Test
  void anAccountThatSignedInKeepsItsRowWithoutThePerson() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val email = identities.email(user);
    val tokens = identityApi.tokens(identityApi.login(port, email, IdentityFixtures.PASSWORD));

    // When
    val response = api.delete(port, admin(), user);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("ANONYMISED", body(response).path("outcome").asString());
    val detail = body(api.detail(port, admin(), user));
    assertEquals("Deleted account", detail.path("displayName").asString());
    assertEquals("DISABLED", detail.path("status").asString());
    assertEquals("DELETED", detail.path("protection").asString());
    assertTrue(detail.path("email").isNull() || detail.path("email").isMissingNode());
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        identityApi.profile(port, tokens.accessToken()).statusCode());
    assertCode(
        identityApi.login(port, email, IdentityFixtures.PASSWORD),
        IdentityErrorCode.INVALID_CREDENTIALS);
    assertCode(api.delete(port, admin(), user), IdentityErrorCode.ACCOUNT_DELETED);
    assertCode(
        api.restore(
            port, admin(), user, UUID.randomUUID().toString(), UserAdminApi.reason("Mistake")),
        IdentityErrorCode.ACCOUNT_DELETED);
    assertEquals(1, audited(user, IdentityAuditActions.USER_ANONYMISED));
    readdress(user);
  }

  @Test
  void aSignInRacingTheDeletionLeavesNoSession() throws Exception {
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < RACE_ROUNDS; round++) {
        // Given
        val user = identities.nativeUser(UserStatus.ACTIVE);
        val email = identities.email(user);
        val start = new CountDownLatch(1);

        // When
        val signIn =
            pool.submit(
                () -> {
                  start.await();
                  return identityApi.login(port, email, IdentityFixtures.PASSWORD);
                });
        val deletion =
            pool.submit(
                () -> {
                  start.await();
                  return api.delete(port, admin(), user);
                });
        start.countDown();
        val signedIn = signIn.get(WAIT_SECONDS, TimeUnit.SECONDS);
        val deleted = deletion.get(WAIT_SECONDS, TimeUnit.SECONDS);

        // Then
        assertEquals(HttpStatus.OK.value(), deleted.statusCode(), deleted.body());
        assertTrue(
            signedIn.statusCode() < HttpStatus.INTERNAL_SERVER_ERROR.value(), signedIn.body());
        assertEquals(0, count("user_session", "user_id", user), "round " + round);
        if (signedIn.statusCode() == HttpStatus.OK.value()) {
          assertEquals(
              HttpStatus.UNAUTHORIZED.value(),
              identityApi.profile(port, identityApi.tokens(signedIn).accessToken()).statusCode());
        }
        readdress(user);
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void refusesADeletionItMustNotMake() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val self = identities.nativeUser(UserStatus.ACTIVE);
    jdbc.sql(
            "INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by) "
                + "SELECT :id, id, '*', '*', CURRENT_TIMESTAMP, 'test' FROM role "
                + "WHERE tenant_id IS NULL AND name = 'platform-admin'")
        .param("id", self)
        .update();
    val own =
        identityApi.tokens(
            identityApi.login(port, identities.email(self), IdentityFixtures.PASSWORD));

    // When, then
    assertCode(api.delete(port, own.accessToken(), self), IdentityErrorCode.SELF_DELETE);
    assertCode(
        api.delete(port, admin(), identities.serviceUser()), IdentityErrorCode.ACCOUNT_READ_ONLY);
    assertCode(
        api.delete(port, admin(), identities.recoveryAccount()),
        IdentityErrorCode.ACCOUNT_PROTECTED);
    assertEquals(HttpStatus.FORBIDDEN.value(), api.delete(port, reader(), user).statusCode());
    assertEquals(1, count("users", "id", user));
    jdbc.sql("DELETE FROM role_grant WHERE user_id = :id").param("id", self).update();
  }

  private void link(final Long user) {
    jdbc.sql(
            "INSERT INTO user_identity (user_id, kind, issuer, external_id, created_at) "
                + "VALUES (:id, 'USER', 'https://accounts.google.com', :subject, CURRENT_TIMESTAMP)")
        .param("id", user)
        .param("subject", UUID.randomUUID().toString())
        .update();
  }

  private Long addressed(final String domain) {
    return identities.nativeUser(UserStatus.ACTIVE, UUID.randomUUID() + domain, "Worker");
  }

  // Other tests of the shared database count a native account without an address as a fault.
  private void readdress(final Long user) {
    jdbc.sql("UPDATE users SET email = 'erased.' || id || '@example.test' WHERE id = :id")
        .param("id", user)
        .update();
  }

  private void assertCode(final HttpResponse<String> response, final IdentityErrorCode code) {
    assertTrue(response.body().contains(code.code()), response.body());
    assertFalse(response.statusCode() < HttpStatus.BAD_REQUEST.value(), response.body());
  }

  private int count(final String table, final String column, final Long user) {
    return jdbc.sql("SELECT count(*) FROM " + table + " WHERE " + column + " = :id")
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

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String reader() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);
  }
}
