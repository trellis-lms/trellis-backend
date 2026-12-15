package io.trellis.app.identity;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.UserAdminApi;
import io.trellis.identity.application.view.AuthTokens;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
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
class UserDirectoryTest {
  private static final String DOMAIN = "@example.test";

  @LocalServerPort private int port;

  private final UserAdminApi api;
  private final IdentityApi identityApi;
  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final JsonMapper json;

  @Test
  void searchMatchesEmailOrNamePrefixIgnoringCase() throws Exception {
    // Given
    val tag = tag();
    val byEmail = identities.nativeUser(UserStatus.ACTIVE, tag + "-mail" + DOMAIN, "Plain Name");
    val byName =
        identities.nativeUser(UserStatus.ACTIVE, UUID.randomUUID() + DOMAIN, tag + " Named");
    identities.nativeUser(UserStatus.ACTIVE, "x" + tag + DOMAIN, "Infix " + tag);

    // When
    val response = api.list(port, admin(), "?q=" + tag.toUpperCase());

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(List.of(byName.toString(), byEmail.toString()), ids(body(response)));
  }

  @Test
  void searchTreatsWildcardsAsLiteralText() throws Exception {
    // Given
    identities.nativeUser(UserStatus.ACTIVE, tag() + DOMAIN, "Wildcard probe");

    // When
    val percent = api.list(port, admin(), "?q=%25");
    val underscore = api.list(port, admin(), "?q=_");

    // Then
    assertTrue(ids(body(percent)).isEmpty());
    assertTrue(ids(body(underscore)).isEmpty());
  }

  @Test
  void keysetPagingWalksEveryMatchOnceNewestFirst() throws Exception {
    // Given
    val tag = tag();
    val created =
        List.of(
            identities.nativeUser(UserStatus.ACTIVE, tag + "-1" + DOMAIN, "First"),
            identities.nativeUser(UserStatus.ACTIVE, tag + "-2" + DOMAIN, "Second"),
            identities.nativeUser(UserStatus.ACTIVE, tag + "-3" + DOMAIN, "Third"));

    // When
    val first = body(api.list(port, admin(), "?q=" + tag + "&first=2"));
    val cursor = first.path("nextCursor").asString();
    val second = body(api.list(port, admin(), "?q=" + tag + "&first=2&after=" + cursor));

    // Then
    assertTrue(first.path("hasNext").asBoolean());
    assertFalse(second.path("hasNext").asBoolean());
    assertNull(second.path("nextCursor").asString(null));
    assertEquals(
        List.of(created.get(2), created.get(1), created.get(0)).stream()
            .map(Object::toString)
            .toList(),
        List.of(ids(first), ids(second)).stream().flatMap(List::stream).toList());
  }

  @Test
  void listFiltersByStatusAndType() throws Exception {
    // Given
    val tag = tag();
    identities.nativeUser(UserStatus.ACTIVE, tag + "-a" + DOMAIN, "Active");
    val disabled = identities.nativeUser(UserStatus.DISABLED, tag + "-d" + DOMAIN, "Disabled");

    // When
    val byStatus = body(api.list(port, admin(), "?q=" + tag + "&status=DISABLED"));
    val byType = body(api.list(port, admin(), "?q=" + tag + "&type=SERVICE"));

    // Then
    assertEquals(List.of(disabled.toString()), ids(byStatus));
    assertTrue(ids(byType).isEmpty());
  }

  @Test
  void invalidFilterOrPageSizeIsABadRequest() throws Exception {
    // When & Then
    assertEquals(
        HttpStatus.BAD_REQUEST.value(), api.list(port, admin(), "?status=SUSPENDED").statusCode());
    assertEquals(HttpStatus.BAD_REQUEST.value(), api.list(port, admin(), "?first=0").statusCode());
    assertEquals(
        HttpStatus.BAD_REQUEST.value(),
        api.list(port, admin(), "?after=not-a-cursor").statusCode());
  }

  @Test
  void detailShowsSecuritySummaryWithoutAnyTokenMaterial() throws Exception {
    // Given
    val session = identities.session(UserStatus.ACTIVE);
    roles.globalReader(session.userId());
    roles.globalAdministrator(session.userId());

    // When
    val response = api.detail(port, admin(), session.userId());

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    val detail = body(response);
    assertEquals(session.userId().toString(), detail.path("id").asString());
    assertEquals("ACTIVE", detail.path("status").asString());
    assertEquals(1, detail.path("activeSessionCount").asInt());
    assertNotNull(detail.path("lastSignInAt").asString(null));
    assertEquals(
        List.of(RoleFixtures.READER_ROLE, RoleFixtures.ADMINISTRATOR_ROLE),
        detail.path("globalRoles").valueStream().map(JsonNode::asString).toList());
    assertFalse(response.body().contains(session.access().hash()));
    assertFalse(response.body().contains(session.refresh().hash()));
    assertFalse(response.body().contains(session.access().raw()));
    assertFalse(response.body().toLowerCase().contains("password"));
  }

  @Test
  void detailOfUnknownUserIsNotFound() throws Exception {
    // When
    val response = api.detail(port, admin(), 9_000_000_000_000L);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
  }

  @Test
  void sessionsListLiveAndEndedSessionsNewestFirstWithoutTokens() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val email = identities.email(user);
    val first = signIn(email);
    val second = signIn(email);
    assertEquals(
        HttpStatus.NO_CONTENT.value(), identityApi.logout(port, first.refreshToken()).statusCode());

    // When
    val response = api.sessions(port, admin(), user, "");

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    val items = body(response).path("items");
    assertEquals(2, items.size());
    assertTrue(items.get(0).path("active").asBoolean());
    assertFalse(items.get(1).path("active").asBoolean());
    assertEquals("LOGOUT", items.get(1).path("endReason").asString());
    assertTrue(
        Long.parseLong(items.get(0).path("id").asString())
            > Long.parseLong(items.get(1).path("id").asString()));
    for (val secret :
        List.of(
            first.accessToken(),
            first.refreshToken(),
            second.accessToken(),
            second.refreshToken())) {
      assertFalse(response.body().contains(secret));
    }
  }

  @Test
  void sessionsOfUnknownUserAreNotFound() throws Exception {
    // When
    val response = api.sessions(port, admin(), 9_000_000_000_000L, "");

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
  }

  @Test
  void listingRequiresUserReadPermission() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val reader = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);

    // When & Then
    assertEquals(HttpStatus.FORBIDDEN.value(), api.list(port, reader, "").statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), api.detail(port, reader, user).statusCode());
    assertEquals(HttpStatus.FORBIDDEN.value(), api.sessions(port, reader, user, "").statusCode());
    assertEquals(HttpStatus.UNAUTHORIZED.value(), api.list(port, null, "").statusCode());
  }

  private AuthTokens signIn(final String email) throws Exception {
    val response = identityApi.login(port, email, IdentityFixtures.PASSWORD);
    assertEquals(HttpStatus.OK.value(), response.statusCode(), "session fixture must sign in");
    return identityApi.tokens(response);
  }

  private JsonNode body(final HttpResponse<String> response) {
    return json.readTree(response.body());
  }

  private static List<String> ids(final JsonNode page) {
    return page.path("items").valueStream().map(item -> item.path("id").asString()).toList();
  }

  private static String admin() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  private static String tag() {
    return "tag" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
  }
}
