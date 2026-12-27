package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.SqlStatementCapture;
import io.trellis.app.support.UserAdminApi;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserDirectoryFilter;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@RequiredArgsConstructor
class UserDirectoryFilterTest {
  private static final String DOMAIN = "@example.test";
  private static final Instant JANUARY = Instant.parse("2021-01-10T08:00:00Z");
  private static final Instant FEBRUARY = Instant.parse("2021-02-10T08:00:00Z");
  private static final Instant MARCH = Instant.parse("2021-03-10T08:00:00Z");

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final RoleGrantStore grants;
  private final UserAdminQueries queries;
  private final MutableClock clock;
  private final JsonMapper json;

  @Test
  void createdRangeIncludesBothEnds() throws Exception {
    // Given
    val tag = tag();
    val january = userCreatedAt(tag, JANUARY);
    val february = userCreatedAt(tag, FEBRUARY);
    val march = userCreatedAt(tag, MARCH);

    // When
    val closed = ids(tag, "&createdFrom=" + JANUARY + "&createdTo=" + FEBRUARY);
    val from = ids(tag, "&createdFrom=" + FEBRUARY);
    val offset = ids(tag, "&createdTo=2021-01-10T15:00:00%2B07:00");

    // Then
    assertEquals(text(february, january), closed);
    assertEquals(text(march, february), from);
    assertEquals(text(january), offset);
  }

  @Test
  void roleCountsOnlyAnUnexpiredGlobalGrant() throws Exception {
    // Given
    val tag = tag();
    val permanent = userCreatedAt(tag, JANUARY);
    val unexpired = userCreatedAt(tag, JANUARY);
    val expired = userCreatedAt(tag, JANUARY);
    val scoped = userCreatedAt(tag, JANUARY);
    userCreatedAt(tag, JANUARY);
    roles.globalReader(permanent);
    roles.readerUntil(unexpired, clock.instant().plusSeconds(3600));
    roles.readerUntil(expired, clock.instant().minusSeconds(3600));
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    scoped,
                    GrantSubjectType.USER,
                    RoleFixtures.READER_ROLE,
                    new ResourceScope("course", "1"),
                    clock.instant(),
                    "role-test-fixture",
                    null));

    // When
    val holders = ids(tag, "&role=" + RoleFixtures.READER_ROLE);

    // Then
    assertEquals(text(unexpired, permanent), holders);
  }

  @Test
  void lastSignInRangeLooksAtTheNewestSessionAndIncludesBothEnds() throws Exception {
    // Given
    val tag = tag();
    val returning = userCreatedAt(tag, JANUARY);
    signInAt(returning, JANUARY);
    signInAt(returning, MARCH);
    val idle = userCreatedAt(tag, JANUARY);
    signInAt(idle, FEBRUARY);
    val never = userCreatedAt(tag, JANUARY);

    // When
    val closed = ids(tag, "&lastSignInFrom=" + FEBRUARY + "&lastSignInTo=" + MARCH);
    val since = ids(tag, "&lastSignInFrom=" + MARCH);
    val until = ids(tag, "&lastSignInTo=" + FEBRUARY);
    val januaryOnly = ids(tag, "&lastSignInFrom=" + JANUARY + "&lastSignInTo=" + JANUARY);
    val neverSignedIn = ids(tag, "&neverSignedIn=true");

    // Then
    assertEquals(text(idle, returning), closed);
    assertEquals(text(returning), since);
    assertEquals(text(idle), until);
    assertTrue(januaryOnly.isEmpty());
    assertEquals(text(never), neverSignedIn);
  }

  @Test
  void filtersNarrowTogether() throws Exception {
    // Given
    val tag = tag();
    val match = userCreatedAt(tag, FEBRUARY);
    val otherStatus = userCreatedAt(tag, FEBRUARY, UserStatus.DISABLED);
    val otherMonth = userCreatedAt(tag, MARCH);
    val otherRole = userCreatedAt(tag, FEBRUARY);
    val neverSignedIn = userCreatedAt(tag, FEBRUARY);
    for (val user : List.of(match, otherStatus, otherMonth, neverSignedIn)) {
      roles.globalReader(user);
    }
    for (val user : List.of(match, otherStatus, otherMonth, otherRole)) {
      signInAt(user, MARCH);
    }

    // When
    val found =
        ids(
            tag,
            "&status=ACTIVE&type=USER&role="
                + RoleFixtures.READER_ROLE
                + "&createdFrom="
                + FEBRUARY
                + "&createdTo="
                + FEBRUARY
                + "&lastSignInFrom="
                + MARCH);

    // Then
    assertEquals(text(match), found);
  }

  @Test
  void everyBadFilterIsNamedInOneValidationProblem() throws Exception {
    // When
    val response =
        api.list(
            port,
            admin(),
            "?status=SUSPENDED&type=ROBOT&role=no-such-role&createdFrom=2021-01-10T08:00:00"
                + "&createdTo=yesterday&neverSignedIn=maybe&q=a%09b");

    // Then
    assertEquals(
        List.of("createdFrom", "createdTo", "neverSignedIn", "q", "role", "status", "type"),
        badFields(response));
  }

  @Test
  void invertedRangesAndNeverWithARangeAreRejected() throws Exception {
    // When
    val inverted =
        api.list(
            port,
            admin(),
            "?createdFrom="
                + MARCH
                + "&createdTo="
                + JANUARY
                + "&lastSignInFrom="
                + MARCH
                + "&lastSignInTo="
                + JANUARY);
    val contradiction = api.list(port, admin(), "?neverSignedIn=true&lastSignInFrom=" + JANUARY);

    // Then
    assertEquals(List.of("createdFrom", "lastSignInFrom"), badFields(inverted));
    assertEquals(List.of("neverSignedIn"), badFields(contradiction));
  }

  @Test
  void filteredPagingNeitherRepeatsNorSkipsWhenAccountsAreAdded() throws Exception {
    // Given
    val tag = tag();
    val created = new ArrayList<Long>();
    for (int i = 0; i < 4; i++) {
      val user = userCreatedAt(tag, FEBRUARY);
      roles.globalReader(user);
      created.add(user);
    }
    val query = "?q=" + tag + "&first=2&role=" + RoleFixtures.READER_ROLE;
    val first = body(api.list(port, admin(), query));
    roles.globalReader(userCreatedAt(tag, FEBRUARY));

    // When
    val second =
        body(api.list(port, admin(), query + "&after=" + first.path("nextCursor").asString()));

    // Then
    assertEquals(text(created.get(3), created.get(2)), ids(first));
    assertEquals(text(created.get(1), created.get(0)), ids(second));
  }

  @Test
  void aFilteredPageIsOneStatementHoweverManyRowsItHolds() throws Exception {
    // Given
    val tag = tag();
    for (int i = 0; i < 3; i++) {
      val user = userCreatedAt(tag, FEBRUARY);
      roles.globalReader(user);
      signInAt(user, MARCH);
    }
    val filter =
        new UserDirectoryFilter(
            tag,
            UserStatus.ACTIVE,
            UserType.USER,
            queries.systemRoleId(RoleFixtures.READER_ROLE).orElseThrow(),
            JANUARY,
            MARCH,
            JANUARY,
            MARCH,
            false);
    val statements = new ArrayList<String>();

    // When
    SqlStatementCapture.start(statements);
    final int rows;
    try {
      rows = queries.page(filter, clock.instant(), null, 20).items().size();
    } finally {
      SqlStatementCapture.stop();
    }

    // Then
    assertEquals(3, rows);
    assertEquals(1, statements.size(), statements.toString());
  }

  @Test
  void filteringStillRequiresUserReadPermission() throws Exception {
    // Given
    val reader = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);

    // When
    val response = api.list(port, reader, "?role=platform-admin&status=UNKNOWN");

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode(), response.body());
  }

  private Long userCreatedAt(final String tag, final Instant instant) {
    return userCreatedAt(tag, instant, UserStatus.ACTIVE);
  }

  private Long userCreatedAt(final String tag, final Instant instant, final UserStatus status) {
    clock.set(instant);
    val user = identities.nativeUser(status, tag + UUID.randomUUID() + DOMAIN, "Filter probe");
    clock.followSystem();
    return user;
  }

  private void signInAt(final Long user, final Instant instant) {
    clock.set(instant);
    identities.signIn(user);
    clock.followSystem();
  }

  private List<String> ids(final String tag, final String filters) throws Exception {
    val response = api.list(port, admin(), "?q=" + tag + filters);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    return ids(body(response));
  }

  private List<String> badFields(final HttpResponse<String> response) {
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode(), response.body());
    val problem = body(response);
    assertEquals("VALIDATION_FAILED", problem.path("code").asString());
    return problem
        .path("errors")
        .valueStream()
        .map(error -> error.path("field").asString())
        .sorted()
        .toList();
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static List<String> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("id").asString()).toList();
  }

  private static List<String> text(final Long... ids) {
    return Arrays.stream(ids).map(Object::toString).toList();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String tag() {
    return "tag" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }
}
