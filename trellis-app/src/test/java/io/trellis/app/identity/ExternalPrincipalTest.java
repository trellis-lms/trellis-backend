package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.common.error.TrellisException;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.GrantTargetValidator;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.ExternalIdentityLimits;
import io.trellis.identity.domain.user.NewExternalAccount;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.identity.infrastructure.persistence.user.UserJpaRepository;
import io.trellis.platform.security.ExternalPrincipal;
import io.trellis.platform.security.ExternalPrincipalKind;
import io.trellis.platform.security.ExternalPrincipalResolver;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;

@SecurityTestContext
@TestPropertySource(properties = "trellis.security.internal-key=external-principal-test-key")
@Import(ExternalPrincipalTest.SqlInspection.class)
@RequiredArgsConstructor
class ExternalPrincipalTest {
  private static final ThreadLocal<List<String>> CAPTURED_SQL = new ThreadLocal<>();
  private static final String INTERNAL_KEY = "external-principal-test-key";
  private static final String ISSUER_PREFIX = "https://issuer-";
  private static final String ISSUER_SUFFIX = ".example.test";
  private static final int RACING_REQUESTS = 8;
  private static final long WAIT_SECONDS = 30;

  @LocalServerPort private int port;
  private final ExternalPrincipalResolver resolver;
  private final ExternalIdentityRepository externalIdentities;
  private final UserRepository users;
  private final UserJpaRepository userRows;
  private final IdentityFixtures fixtures;
  private final TestApiClient api;
  private final IdentityApi identityApi;
  private final GrantTargetValidator grantTargets;
  private final RoleGrantStore grants;
  private final JdbcClient jdbc; // Counting rows has no repository API; this only reads.
  private final Clock clock;

  @Test
  void shouldCreateOneUserAndOneIdentityWhenTwoFirstSignInsCollide() throws Exception {
    // Given
    val principal = newPrincipal();
    val winnerHasInserted = new CountDownLatch(1);
    val loserIsWaiting = new CountDownLatch(1);

    // When
    val winner = new ForcedWinner(principal, winnerHasInserted, loserIsWaiting);
    val executor = Executors.newFixedThreadPool(2);
    try {
      val winnerId = executor.submit(winner);
      assertTrue(winnerHasInserted.await(WAIT_SECONDS, TimeUnit.SECONDS));
      val loserId = executor.submit(() -> resolver.resolve(principal));
      awaitBlockedOnLock(loserIsWaiting);

      // Then
      assertEquals(
          winnerId.get(WAIT_SECONDS, TimeUnit.SECONDS),
          loserId.get(WAIT_SECONDS, TimeUnit.SECONDS));
    } finally {
      executor.shutdownNow();
    }
    assertEquals(1, identitiesOf(principal));
    assertEquals(0, usersWithoutIdentity());
  }

  @Test
  void shouldCreateOneUserForManySimultaneousFirstSignIns() throws Exception {
    // Given
    val principal = newPrincipal();
    val barrier = new CyclicBarrier(RACING_REQUESTS);
    val executor = Executors.newFixedThreadPool(RACING_REQUESTS);

    // When
    val resolved = new ArrayList<Future<Long>>();
    try {
      for (int request = 0; request < RACING_REQUESTS; request++) {
        resolved.add(executor.submit(() -> resolveAfter(barrier, principal)));
      }
      val ids = new ArrayList<Long>();
      for (val future : resolved) {
        ids.add(future.get(WAIT_SECONDS, TimeUnit.SECONDS));
      }

      // Then
      assertEquals(1, ids.stream().distinct().count());
    } finally {
      executor.shutdownNow();
    }
    assertEquals(1, identitiesOf(principal));
    assertEquals(0, usersWithoutIdentity());
  }

  @Test
  void shouldReadOnceAndWriteNothingForAKnownPrincipal() {
    // Given
    val principal = newPrincipal();
    val userId = resolver.resolve(principal);
    val statements = new ArrayList<String>();

    // When
    val repeated = resolveAndCaptureSql(principal, statements);

    // Then
    assertEquals(userId, repeated);
    assertEquals(1, statements.size());
    assertTrue(statements.getFirst().startsWith("select "));
    assertTrue(statements.getFirst().contains("user_identity"));
    assertEquals(1, identitiesOf(principal));
  }

  @Test
  void shouldAuditTheProvisioningOnceAndNeverOnRepeat() {
    // Given
    val principal = newPrincipal();

    // When
    val userId = resolver.resolve(principal);
    resolver.resolve(principal);

    // Then
    assertEquals(1, provisioningAudits(userId));
  }

  @Test
  void shouldKeepAnOidcAccountSeparateFromANativeAccountWithTheSameEmail() {
    // Given
    val nativeId = fixtures.nativeUser(UserStatus.ACTIVE);
    val sharedEmail = fixtures.email(nativeId);
    val principal = principalWithEmail(sharedEmail);

    // When
    val externalId = resolver.resolve(principal);

    // Then
    assertNotEquals(nativeId, externalId);
    assertNull(users.userById(externalId).orElseThrow().email());
    assertEquals(nativeId, users.userByEmail(new EmailAddress(sharedEmail)).orElseThrow().id());
    assertTrue(externalIdentities.externalIdentityKind(nativeId).isEmpty());
    assertEquals(UserType.USER, externalIdentities.externalIdentityKind(externalId).orElseThrow());
  }

  @Test
  void shouldRejectADisabledExternalUser() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    assertEquals(200, profileByToken(subject).statusCode());
    disable(
        externalIdentities
            .findUser(TestJwtIssuer.ISSUER, UserType.USER, subject)
            .orElseThrow()
            .id());

    // When
    val response = profileByToken(subject);

    // Then
    assertEquals(401, response.statusCode());
  }

  @Test
  void shouldRejectAnOversizedClaimInsteadOfTruncatingIt() {
    // Given
    val oversized =
        new ExternalPrincipal(
            ExternalPrincipalKind.USER,
            issuer(),
            "s".repeat(ExternalIdentityLimits.EXTERNAL_ID + 1),
            "Name",
            null);

    // When & Then
    assertThrows(BadCredentialsException.class, () -> resolver.resolve(oversized));
    assertEquals(
        0,
        jdbc.sql("SELECT count(*) FROM user_identity WHERE issuer = :issuer")
            .param("issuer", oversized.issuer())
            .query(Integer.class)
            .single());
  }

  @Test
  void shouldRejectAControlCharacterInTheSubject() {
    // Given
    val withNul =
        new ExternalPrincipal(ExternalPrincipalKind.USER, issuer(), "subject\u0000", "Name", null);

    // When & Then
    assertThrows(BadCredentialsException.class, () -> resolver.resolve(withNul));
    assertEquals(
        0,
        jdbc.sql("SELECT count(*) FROM user_identity WHERE issuer = :issuer")
            .param("issuer", withNul.issuer())
            .query(Integer.class)
            .single());
  }

  @Test
  void shouldDropAControlCharacterFromTheEmailAndAcceptThePrincipal() {
    // Given
    val badEmail =
        new ExternalPrincipal(
            ExternalPrincipalKind.USER,
            issuer(),
            UUID.randomUUID().toString(),
            "Name",
            "a\u0000@example.test");

    // When
    val acceptedId = resolver.resolve(badEmail);

    // Then
    assertTrue(acceptedId > 0);
    assertNull(
        jdbc.sql("SELECT email FROM user_identity WHERE user_id = :id")
            .param("id", acceptedId)
            .query()
            .singleRow()
            .get("email"));
  }

  @Test
  void shouldBoundAnOversizedDisplayNameToItsColumn() {
    // Given
    val principal =
        new ExternalPrincipal(
            ExternalPrincipalKind.USER,
            issuer(),
            UUID.randomUUID().toString(),
            "n".repeat(ExternalIdentityLimits.DISPLAY_NAME + 50),
            null);

    // When
    val userId = resolver.resolve(principal);

    // Then
    assertEquals(
        ExternalIdentityLimits.DISPLAY_NAME,
        users.userById(userId).orElseThrow().displayName().length());
  }

  @Test
  void shouldGiveAnOidcUserNoDefaultRolesByTokenOrByUserIdHeader() throws Exception {
    // Given
    val subject = UUID.randomUUID().toString();
    val byToken = profileByToken(subject);
    val userId =
        externalIdentities
            .findUser(TestJwtIssuer.ISSUER, UserType.USER, subject)
            .orElseThrow()
            .id();

    // When
    val byHeader = profileByHeader(userId.toString());

    // Then
    assertEquals(200, byToken.statusCode());
    assertTrue(identityApi.user(byToken).permissions().isEmpty());
    assertEquals(200, byHeader.statusCode());
    assertTrue(identityApi.user(byHeader).permissions().isEmpty());
  }

  @Test
  void shouldRejectADisabledExternalUserThroughTheUserIdHeader() throws Exception {
    // Given
    val userId = resolver.resolve(newPrincipal());
    assertEquals(200, profileByHeader(userId.toString()).statusCode());
    disable(userId);

    // When
    val response = profileByHeader(userId.toString());

    // Then
    assertEquals(401, response.statusCode());
  }

  @Test
  void shouldRejectAnExternalServiceThroughTheUserIdHeader() throws Exception {
    // Given
    val serviceId =
        resolver.resolve(
            new ExternalPrincipal(
                ExternalPrincipalKind.SERVICE,
                issuer(),
                "client-" + UUID.randomUUID(),
                null,
                null));

    // When
    val response = profileByHeader(serviceId.toString());

    // Then
    assertEquals(401, response.statusCode());
  }

  @Test
  void shouldGiveAServiceUserNoDefaultRolesButKeepItsStoredGrant() throws Exception {
    // Given
    val humanId = fixtures.nativeUser(UserStatus.ACTIVE);
    val serviceId = fixtures.serviceUser();
    val withoutGrant = profileByHeader(serviceId.toString());
    grantTranscriptWorker(serviceId);

    // When
    val withGrant = profileByHeader(serviceId.toString());

    // Then
    assertFalse(identityApi.user(profileByHeader(humanId.toString())).permissions().isEmpty());
    assertTrue(identityApi.user(withoutGrant).permissions().isEmpty());
    assertEquals(
        List.of("caption-source-key:read", "video-transcript:record"),
        identityApi.user(withGrant).permissions());
  }

  @Test
  void shouldAcceptAnExternalUserAsAGrantSubjectOfItsOwnType() {
    // Given
    val externalId = resolver.resolve(newPrincipal());

    // When & Then
    grantTargets.requireValid(GrantSubjectType.USER, externalId, ResourceScope.global());
  }

  @Test
  void shouldRejectAGrantSubjectWhoseTypeDiffersFromTheUsersType() {
    // Given
    val externalId = resolver.resolve(newPrincipal());

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () ->
                grantTargets.requireValid(
                    GrantSubjectType.SERVICE, externalId, ResourceScope.global()));

    // Then
    assertEquals(IdentityErrorCode.INVALID_GRANT_SUBJECT, failure.errorCode());
  }

  private ExternalPrincipal newPrincipal() {
    return principalWithEmail(null);
  }

  private ExternalPrincipal principalWithEmail(final String email) {
    return new ExternalPrincipal(
        ExternalPrincipalKind.USER,
        issuer(),
        UUID.randomUUID().toString(),
        "External person",
        email);
  }

  private static String issuer() {
    return ISSUER_PREFIX + UUID.randomUUID() + ISSUER_SUFFIX;
  }

  private Long resolveAfter(final CyclicBarrier barrier, final ExternalPrincipal principal)
      throws Exception {
    barrier.await(WAIT_SECONDS, TimeUnit.SECONDS);
    return resolver.resolve(principal);
  }

  private Long resolveAndCaptureSql(
      final ExternalPrincipal principal, final List<String> statements) {
    CAPTURED_SQL.set(statements);
    try {
      return resolver.resolve(principal);
    } finally {
      CAPTURED_SQL.remove();
    }
  }

  private void awaitBlockedOnLock(final CountDownLatch loserIsWaiting) throws InterruptedException {
    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_SECONDS);
    while (System.nanoTime() < deadline) {
      val waiting =
          jdbc.sql("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'")
              .query(Integer.class)
              .single();
      if (waiting > 0) {
        loserIsWaiting.countDown();
        return;
      }
      Thread.sleep(25);
    }
    throw new AssertionError("The second sign-in never waited on the first one's insert");
  }

  private int identitiesOf(final ExternalPrincipal principal) {
    return jdbc.sql(
            "SELECT count(*) FROM user_identity WHERE issuer = :issuer AND external_id = :externalId")
        .param("issuer", principal.issuer())
        .param("externalId", principal.externalId())
        .query(Integer.class)
        .single();
  }

  private int provisioningAudits(final Long userId) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_event WHERE action = :action AND aggregate_id = :id")
        .param("action", IdentityAuditActions.USER_PROVISIONED)
        .param("id", userId.toString())
        .query(Integer.class)
        .single();
  }

  private int usersWithoutIdentity() {
    return jdbc.sql(
            "SELECT count(*) FROM users u WHERE u.email IS NULL AND NOT EXISTS (SELECT 1 FROM user_identity i WHERE i.user_id = u.id)")
        .query(Integer.class)
        .single();
  }

  private void disable(final Long userId) {
    fixtures
        .tx()
        .executeWithoutResult(
            tx -> {
              val row = userRows.findById(userId).orElseThrow();
              row.setStatus(UserStatus.DISABLED);
              userRows.save(row);
            });
  }

  private void grantTranscriptWorker(final Long userId) {
    fixtures
        .tx()
        .executeWithoutResult(
            tx ->
                grants.grant(
                    userId,
                    GrantSubjectType.SERVICE,
                    "transcript-worker",
                    ResourceScope.global(),
                    clock.instant(),
                    "external-principal-test",
                    null));
  }

  private HttpResponse<String> profileByToken(final String subject) throws Exception {
    return api.request(port, "GET", "/api/auth/me", TestJwtIssuer.jwt(subject, null), null);
  }

  private HttpResponse<String> profileByHeader(final String userId) throws Exception {
    val headers =
        Map.of(HttpHeaderNames.INTERNAL_KEY, INTERNAL_KEY, HttpHeaderNames.USER_ID, userId);
    return api.request(port, "GET", "/api/auth/me", null, null, headers);
  }

  /**
   * Holds an uncommitted insert of the principal's rows until the other sign-in is blocked on it,
   * which is the one interleaving that makes the unique key fail in production.
   */
  @RequiredArgsConstructor
  private final class ForcedWinner implements Callable<Long> {
    private final ExternalPrincipal principal;
    private final CountDownLatch hasInserted;
    private final CountDownLatch otherIsWaiting;

    @Override
    public Long call() {
      return fixtures
          .tx()
          .execute(
              tx -> {
                val id = externalIdentities.createAccount(accountOf(principal));
                hasInserted.countDown();
                await(otherIsWaiting);
                return id;
              });
    }

    private NewExternalAccount accountOf(final ExternalPrincipal source) {
      return new NewExternalAccount(
          UserType.USER,
          source.displayName(),
          source.issuer(),
          source.externalId(),
          source.email(),
          clock.instant());
    }

    private static void await(final CountDownLatch latch) {
      try {
        if (!latch.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
          throw new AssertionError("The second sign-in never started");
        }
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
        throw new AssertionError(interrupted);
      }
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class SqlInspection {
    @Bean
    HibernatePropertiesCustomizer captureExternalPrincipalSql() {
      return properties ->
          properties.put(
              "hibernate.session_factory.statement_inspector",
              (StatementInspector)
                  sql -> {
                    val captured = CAPTURED_SQL.get();
                    if (captured != null) {
                      captured.add(sql.toLowerCase(Locale.ROOT));
                    }
                    return sql;
                  });
    }
  }
}
