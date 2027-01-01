package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.UserAdminApi;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Rules of the "last administrator" protection. The database is shared with other test classes, so
 * each test starts with no stored holder of {@code user:manage} and puts the previous ones back.
 */
@SecurityTestContext
@RequiredArgsConstructor
class LastAdminProtectionTest {
  private static final String REASON = "Account review";
  private static final String HOLDER_GRANTS =
      """
      FROM role_grant
      WHERE role_id IN (SELECT rp.role_id FROM role_permission rp WHERE rp.permission = :permission)
      """;
  private static final int RACE_ROUNDS = 5;
  private static final int WAIT_SECONDS = 20;

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final RoleGrantStore grants;
  private final PermissionHolders holders;
  private final JdbcClient jdbc; // Setup and assertions on rows that have no repository API.
  private final Clock clock;
  private final JsonMapper json;

  private List<Map<String, Object>> storedHolderGrants = List.of();
  private final Map<Long, Long> grantOf = new java.util.concurrent.ConcurrentHashMap<>();

  @BeforeEach
  void removeStoredHolders() {
    storedHolderGrants =
        jdbc.sql("SELECT * " + HOLDER_GRANTS)
            .param("permission", IdentityPermissions.USER_MANAGE)
            .query()
            .listOfRows();
    deleteStoredHolders();
  }

  @AfterEach
  void restoreStoredHolders() {
    deleteStoredHolders();
    for (val row : storedHolderGrants) {
      jdbc.sql(
              """
              INSERT INTO role_grant(id, user_id, role_id, scope_type, scope_id, granted_at, granted_by, expires_at)
              OVERRIDING SYSTEM VALUE
              VALUES (:id, :user_id, :role_id, :scope_type, :scope_id, :granted_at, :granted_by, :expires_at)
              """)
          .params(row)
          .update();
    }
  }

  @Test
  void theOnlyActiveAdministratorCannotBeSuspended() throws Exception {
    // Given
    val only = administrator();

    // When
    val response = suspend(only);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals(IdentityErrorCode.LAST_ADMIN_ACCOUNT.code(), code(response));
    assertEquals("ACTIVE", status(only));
  }

  @Test
  void theOnlyActiveAdministratorCannotBeDeletedAndIsListedAsSuch() throws Exception {
    // Given
    val only = administrator();
    val outsider = jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);

    // When
    val response = api.delete(port, outsider, only);
    val detail = api.detail(port, outsider, only);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals(IdentityErrorCode.LAST_ADMIN_ACCOUNT.code(), code(response));
    assertEquals("ACTIVE", status(only));
    assertEquals("LAST_ADMIN", json.readTree(detail.body()).path("protection").asString());
  }

  @Test
  void anAdministratorCanBeSuspendedWhileAnotherActiveOneRemains() throws Exception {
    // Given
    val target = administrator();
    val remaining = administrator();

    // When
    val response = suspend(target);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals("DISABLED", status(target));
    assertEquals("ACTIVE", status(remaining));
  }

  @Test
  void aSuspendedExpiredOrMachineHolderIsNotARemainingAdministrator() throws Exception {
    // Given
    val only = administrator();
    val suspended = administrator();
    jdbc.sql("UPDATE users SET status = 'DISABLED' WHERE id = :id").param("id", suspended).update();
    val expired = identities.nativeUser(UserStatus.ACTIVE);
    grant(expired, GrantSubjectType.USER, clock.instant().minusSeconds(60));
    val machine = identities.serviceUser();
    grant(machine, GrantSubjectType.SERVICE, null);

    // When
    val response = suspend(only);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals(IdentityErrorCode.LAST_ADMIN_ACCOUNT.code(), code(response));
  }

  @Test
  void anAccountThatIsNotAnAdministratorCanBeSuspendedWhoeverElseExists() throws Exception {
    // Given
    administrator();
    val ordinary = identities.nativeUser(UserStatus.ACTIVE);

    // When
    val response = suspend(ordinary);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
  }

  @Test
  void twoConcurrentSuspendsOfTheLastTwoAdministratorsLeaveExactlyOneActive() throws Exception {
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < RACE_ROUNDS; round++) {
        // Given
        deleteStoredHolders();
        val first = administrator();
        val second = administrator();
        val start = new CountDownLatch(1);
        val ready = new CountDownLatch(2);
        // The callers are token principals, so neither request depends on the state of the
        // accounts being suspended: both reach the use case, and only the lock can order them.
        val firstRequest = pool.submit(raced(ready, start, first));
        val secondRequest = pool.submit(raced(ready, start, second));
        assertTrue(ready.await(WAIT_SECONDS, TimeUnit.SECONDS));

        // When
        start.countDown();
        val statuses =
            new ArrayList<>(
                List.of(
                    firstRequest.get(WAIT_SECONDS, TimeUnit.SECONDS),
                    secondRequest.get(WAIT_SECONDS, TimeUnit.SECONDS)));
        Collections.sort(statuses);

        // Then
        assertEquals(
            List.of(HttpStatus.OK.value(), HttpStatus.CONFLICT.value()),
            statuses,
            "round " + round);
        assertEquals(
            List.of("ACTIVE", "DISABLED"),
            List.of(status(first), status(second)).stream().sorted().toList(),
            "round " + round);
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void revokingTheLastAdministratorsGrantIsRefused() throws Exception {
    // Given
    val only = administrator();

    // When
    val response = revokeGrant(only);

    // Then
    assertEquals(HttpStatus.CONFLICT.value(), response.statusCode(), response.body());
    assertEquals(IdentityErrorCode.LAST_ADMIN_ACCOUNT.code(), code(response));
    assertEquals(1, grantRows(only));
  }

  @Test
  void revokingOneOfTwoAdministratorsGrantsSucceeds() throws Exception {
    // Given
    val target = administrator();
    administrator();

    // When
    val response = revokeGrant(target);

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), response.statusCode(), response.body());
    assertEquals(0, grantRows(target));
  }

  @Test
  void concurrentSuspendAndGrantRevocationOfTheLastTwoAdministratorsLeaveOne() throws Exception {
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < RACE_ROUNDS; round++) {
        // Given
        deleteStoredHolders();
        val suspended = administrator();
        val revoked = administrator();
        val start = new CountDownLatch(1);
        val ready = new CountDownLatch(2);
        val suspend =
            pool.submit(
                (Callable<Integer>)
                    () -> {
                      ready.countDown();
                      start.await();
                      return suspend(suspended).statusCode();
                    });
        val revoke =
            pool.submit(
                (Callable<Integer>)
                    () -> {
                      ready.countDown();
                      start.await();
                      return revokeGrant(revoked).statusCode();
                    });
        assertTrue(ready.await(WAIT_SECONDS, TimeUnit.SECONDS));

        // When
        start.countDown();
        val statuses =
            List.of(
                suspend.get(WAIT_SECONDS, TimeUnit.SECONDS),
                revoke.get(WAIT_SECONDS, TimeUnit.SECONDS));

        // Then
        val remaining =
            jdbc.sql(
                    """
                    SELECT count(*) FROM role_grant rg JOIN users u ON u.id = rg.user_id
                     WHERE rg.id IN (:grants) AND u.status = 'ACTIVE'
                    """)
                .param("grants", List.of(grantOf.get(suspended), grantOf.get(revoked)))
                .query(Integer.class)
                .single();
        assertEquals(1, remaining, "round " + round + " statuses " + statuses);
        assertEquals(
            1, statuses.stream().filter(code -> code == HttpStatus.CONFLICT.value()).count());
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void twoConcurrentDeletesOfTheLastTwoAdministratorsLeaveExactlyOne() throws Exception {
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < RACE_ROUNDS; round++) {
        // Given
        deleteStoredHolders();
        val first = administrator();
        val second = administrator();

        // When
        val statuses = together(pool, () -> delete(first), () -> delete(second));

        // Then
        assertEquals(
            List.of(HttpStatus.OK.value(), HttpStatus.CONFLICT.value()),
            statuses.stream().sorted().toList(),
            "round " + round);
        assertEquals(
            List.of("ACTIVE", "DISABLED"),
            List.of(status(first), status(second)).stream().sorted().toList(),
            "round " + round);
        readdress(first);
        readdress(second);
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void concurrentDeleteAndGrantRevocationOfTheLastTwoAdministratorsLeaveOne() throws Exception {
    val pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < RACE_ROUNDS; round++) {
        // Given
        deleteStoredHolders();
        val deleted = administrator();
        val revoked = administrator();

        // When
        val statuses =
            together(pool, () -> delete(deleted), () -> revokeGrant(revoked).statusCode());

        // Then
        assertEquals(
            1,
            statuses.stream().filter(code -> code == HttpStatus.CONFLICT.value()).count(),
            "round " + round + " statuses " + statuses);
        val remaining =
            jdbc.sql(
                    """
                    SELECT count(*) FROM role_grant rg JOIN users u ON u.id = rg.user_id
                     WHERE rg.id IN (:grants) AND u.status = 'ACTIVE'
                    """)
                .param("grants", List.of(grantOf.get(deleted), grantOf.get(revoked)))
                .query(Integer.class)
                .single();
        assertEquals(1, remaining, "round " + round + " statuses " + statuses);
        readdress(deleted);
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void theHolderLockMakesASecondTransactionWaitUntilTheFirstEnds() throws Exception {
    // Given
    administrator();
    val acquired = new CountDownLatch(1);
    val events = Collections.synchronizedList(new ArrayList<String>());
    val pool = Executors.newFixedThreadPool(2);
    try {
      Future<?> first =
          pool.submit(
              () ->
                  identities
                      .tx()
                      .executeWithoutResult(
                          tx -> {
                            holders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
                            acquired.countDown();
                            awaitBlockedLockWaiter();
                            events.add("first releases");
                          }));
      assertTrue(acquired.await(WAIT_SECONDS, TimeUnit.SECONDS));

      // When
      Future<?> second =
          pool.submit(
              () ->
                  identities
                      .tx()
                      .executeWithoutResult(
                          tx -> {
                            holders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
                            events.add("second acquires");
                          }));
      first.get(WAIT_SECONDS, TimeUnit.SECONDS);
      second.get(WAIT_SECONDS, TimeUnit.SECONDS);

      // Then
      assertEquals(List.of("first releases", "second acquires"), events);
    } finally {
      pool.shutdownNow();
    }
  }

  /** Runs both requests from the same starting line and gives their statuses in order. */
  private List<Integer> together(
      final ExecutorService pool, final Callable<Integer> one, final Callable<Integer> other)
      throws Exception {
    val start = new CountDownLatch(1);
    val ready = new CountDownLatch(2);
    val requests =
        Stream.of(one, other)
            .map(
                request ->
                    pool.submit(
                        (Callable<Integer>)
                            () -> {
                              ready.countDown();
                              start.await();
                              return request.call();
                            }))
            .toList();
    assertTrue(ready.await(WAIT_SECONDS, TimeUnit.SECONDS));
    start.countDown();
    val statuses = new ArrayList<Integer>();
    for (val request : requests) {
      statuses.add(request.get(WAIT_SECONDS, TimeUnit.SECONDS));
    }
    return statuses;
  }

  private int delete(final Long target) throws Exception {
    return api.delete(
            port, jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE), target)
        .statusCode();
  }

  // Other tests of the shared database count a native account without an address as a fault.
  private void readdress(final Long user) {
    jdbc.sql(
            "UPDATE users SET email = 'erased.' || id || '@example.test' WHERE id = :id AND email IS NULL")
        .param("id", user)
        .update();
  }

  private Callable<Integer> raced(
      final CountDownLatch ready, final CountDownLatch start, final Long target) {
    return () -> {
      val actor = jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
      ready.countDown();
      start.await();
      return api.suspend(
              port, actor, target, UUID.randomUUID().toString(), UserAdminApi.reason(REASON))
          .statusCode();
    };
  }

  /** Waits until another session is blocked on a lock, which proves the first one holds it. */
  private void awaitBlockedLockWaiter() {
    val deadline = System.nanoTime() + Duration.ofSeconds(WAIT_SECONDS).toNanos();
    while (System.nanoTime() < deadline) {
      val waiting =
          jdbc.sql(
                  "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database() AND wait_event_type = 'Lock'")
              .query(Integer.class)
              .single();
      if (waiting > 0) {
        return;
      }
      Thread.onSpinWait();
    }
    throw new IllegalStateException("no transaction waited for the holder lock");
  }

  private Long administrator() {
    val user = identities.nativeUser(UserStatus.ACTIVE);
    grantOf.put(user, roles.globalAdministrator(user).id());
    return user;
  }

  private void grant(final Long user, final GrantSubjectType type, final java.time.Instant expiry) {
    identities
        .tx()
        .executeWithoutResult(
            tx ->
                grants.grant(
                    user,
                    type,
                    RoleFixtures.ADMINISTRATOR_ROLE,
                    ResourceScope.global(),
                    clock.instant(),
                    "last-admin-test",
                    expiry));
  }

  private HttpResponse<String> suspend(final Long target) throws Exception {
    return api.suspend(
        port,
        jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE),
        target,
        UUID.randomUUID().toString(),
        UserAdminApi.reason(REASON));
  }

  private HttpResponse<String> revokeGrant(final Long user) throws Exception {
    return http.request(
        port,
        "DELETE",
        "/api/platform/role-grants/" + grantOf.get(user),
        jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE),
        null);
  }

  private int grantRows(final Long user) {
    return jdbc.sql("SELECT count(*) FROM role_grant WHERE id = :id")
        .param("id", grantOf.get(user))
        .query(Integer.class)
        .single();
  }

  private void deleteStoredHolders() {
    jdbc.sql("DELETE " + HOLDER_GRANTS)
        .param("permission", IdentityPermissions.USER_MANAGE)
        .update();
  }

  private String status(final Long user) {
    return jdbc.sql("SELECT status FROM users WHERE id = :id")
        .param("id", user)
        .query(String.class)
        .single();
  }

  private String code(final HttpResponse<String> response) {
    return json.readTree(response.body()).path("code").asString();
  }
}
