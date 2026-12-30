package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.domain.user.UserStatus;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@RequiredArgsConstructor
class StartTeachingTest {
  private static final String TEACHING = "/api/me/teaching";
  private static final String GRANTS = "/api/platform/role-grants";
  private static final String SETTINGS = "/api/admin/settings/auth-methods";

  @LocalServerPort private int port;

  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final TestApiClient http;
  private final JdbcClient jdbc; // Reads grants and audit rows, which the caller cannot list.

  @Test
  void aPersonGivesOnlyThemselvesTheInstructorRoleAndTeachesAtOnce() throws Exception {
    // Given
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val other = identities.nativeUser(UserStatus.ACTIVE);
    val token = http.login(port, user);
    assertEquals("AVAILABLE", status(token));
    assertEquals(HttpStatus.FORBIDDEN.value(), createClass(token).statusCode());

    // When: whatever the body asks for is not read.
    val started =
        http.request(
            port,
            "POST",
            TEACHING,
            token,
            Map.of("role", RoleFixtures.ADMINISTRATOR_ROLE, "userId", other));
    val repeated = http.request(port, "POST", TEACHING, token, null);

    // Then: the same token may teach.
    assertEquals(HttpStatus.OK.value(), started.statusCode(), started.body());
    assertEquals(HttpStatus.OK.value(), repeated.statusCode(), repeated.body());
    assertEquals(List.of("instructor"), grantedRoles(user));
    assertEquals(List.of(), grantedRoles(other));
    assertEquals("TEACHING", status(token));
    assertEquals(HttpStatus.CREATED.value(), createClass(token).statusCode());
    assertEquals(1, audited(user));
  }

  @Test
  void anAnonymousCallerIsRefused() throws Exception {
    assertEquals(
        HttpStatus.UNAUTHORIZED.value(),
        http.request(port, "POST", TEACHING, null, null).statusCode());
  }

  @Test
  void switchedOffRefusesNewTeachersAndKeepsTheOnesWhoTeach() throws Exception {
    // Given
    val admin = administrator();
    val teacher = http.login(port, identities.nativeUser(UserStatus.ACTIVE));
    assertEquals(
        HttpStatus.OK.value(), http.request(port, "POST", TEACHING, teacher, null).statusCode());
    val newcomerId = identities.nativeUser(UserStatus.ACTIVE);
    val newcomer = http.login(port, newcomerId);
    try {
      // When
      val saved = save(admin, false);
      // Saving the sign-in methods without the switch keeps it off.
      val kept = save(admin, null);

      // Then
      assertEquals(false, saved.path("selfTeaching").asBoolean());
      assertEquals(false, kept.path("selfTeaching").asBoolean());
      assertEquals(false, kept.path("history").get(0).path("selfTeaching").asBoolean());
      assertEquals("SWITCHED_OFF", status(newcomer));
      assertCode(
          http.request(port, "POST", TEACHING, newcomer, null),
          IdentityErrorCode.TEACHING_START_DISABLED);
      assertEquals(List.of(), grantedRoles(newcomerId));
      assertEquals("TEACHING", status(teacher));
      assertEquals(HttpStatus.CREATED.value(), createClass(teacher).statusCode());
    } finally {
      save(admin, true);
    }
    assertEquals("AVAILABLE", status(newcomer));
  }

  @Test
  void aRoleAnAdministratorRemovedCannotBeTakenBack() throws Exception {
    // Given
    val admin = administrator();
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val token = http.login(port, user);
    http.request(port, "POST", TEACHING, token, null);

    // When
    val revoked =
        http.request(port, "DELETE", GRANTS + "/" + grantId(user), admin, null).statusCode();

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), revoked);
    assertEquals("REMOVED", status(token));
    assertCode(
        http.request(port, "POST", TEACHING, token, null), IdentityErrorCode.TEACHING_REMOVED);
    assertEquals(List.of(), grantedRoles(user));

    // An administrator can give it again.
    val body = new HashMap<String, Object>();
    body.put("subjectType", "USER");
    body.put("subjectId", user.toString());
    body.put("role", "instructor");
    body.put("scopeType", "*");
    body.put("scopeId", "*");
    val granted =
        http.request(
            port, "POST", GRANTS, admin, body, Map.of("Idempotency-Key", UUID.randomUUID() + ""));
    assertEquals(HttpStatus.CREATED.value(), granted.statusCode(), granted.body());
    assertEquals("TEACHING", status(token));
  }

  @Test
  void aGrantThatRanOutCannotBeRenewedByItsHolder() throws Exception {
    // Given: an administrator gave the role for a limited time, which is over.
    val user = identities.nativeUser(UserStatus.ACTIVE);
    val token = http.login(port, user);
    jdbc.sql(
            "INSERT INTO role_grant (user_id, role_id, scope_type, scope_id, granted_at, granted_by, expires_at) "
                + "SELECT :id, id, '*', '*', CURRENT_TIMESTAMP - INTERVAL '2 days', 'test', "
                + "CURRENT_TIMESTAMP - INTERVAL '1 day' FROM role "
                + "WHERE tenant_id IS NULL AND name = 'instructor'")
        .param("id", user)
        .update();

    // When, then
    assertEquals("REMOVED", status(token));
    assertCode(
        http.request(port, "POST", TEACHING, token, null), IdentityErrorCode.TEACHING_REMOVED);
  }

  private String administrator() throws Exception {
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(userId);
    return http.login(port, userId);
  }

  private JsonNode save(final String admin, final Boolean selfTeaching) throws Exception {
    val current = http.assertJsonBody(http.request(port, "GET", SETTINGS, admin, null), 200);
    val body = new HashMap<String, Object>();
    body.put("password", current.path("authMethods").path("password").asBoolean());
    body.put("google", current.path("authMethods").path("google").asBoolean());
    body.put("expectedRevision", current.path("revision").asLong());
    body.put("reason", "Reviewed");
    if (selfTeaching != null) {
      body.put("selfTeaching", selfTeaching);
    }
    return http.assertJsonBody(http.request(port, "PUT", SETTINGS, admin, body), 200);
  }

  private String status(final String token) throws Exception {
    return http.assertJsonBody(http.request(port, "GET", TEACHING, token, null), 200)
        .path("status")
        .asString();
  }

  private HttpResponse<String> createClass(final String token) throws Exception {
    return http.request(port, "POST", "/api/classes", token, Map.of("name", "Class 1"));
  }

  private List<String> grantedRoles(final Long user) {
    return jdbc.sql(
            "SELECT r.name FROM role_grant g JOIN role r ON r.id = g.role_id WHERE g.user_id = :id")
        .param("id", user)
        .query(String.class)
        .list();
  }

  private Long grantId(final Long user) {
    return jdbc.sql("SELECT id FROM role_grant WHERE user_id = :id")
        .param("id", user)
        .query(Long.class)
        .single();
  }

  private int audited(final Long user) {
    return jdbc.sql(
            "SELECT count(*) FROM audit_event WHERE aggregate_id = :id AND action = :action")
        .param("id", user.toString())
        .param("action", IdentityAuditActions.TEACHING_STARTED)
        .query(Integer.class)
        .single();
  }

  private void assertCode(final HttpResponse<String> response, final IdentityErrorCode code) {
    assertTrue(response.body().contains(code.code()), response.body());
  }
}
