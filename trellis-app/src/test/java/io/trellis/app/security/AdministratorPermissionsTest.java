package io.trellis.app.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.identity.api.security.ServiceOnlyPermissions;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.api.security.PublicVideoPermissions;
import io.trellis.learningcontent.api.security.ReviewPermissions;
import io.trellis.learningcontent.api.security.VideoPermissions;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * An administrator has full rights: only what a worker alone answers is missing from
 * platform-admin.
 */
@SecurityTestContext
@RequiredArgsConstructor
class AdministratorPermissionsTest {
  private static final List<String> TEACHING_READS =
      List.of(
          "/api/home/teacher",
          "/api/classes",
          "/api/exam-rounds",
          "/api/question-banks",
          "/api/question-sets",
          "/api/video-lessons",
          "/api/live-challenges");

  // Result writes of the workers: an administrator does not answer for one.
  private static final Set<String> WORKER_ANSWERS =
      Set.of(
          VideoPermissions.RECORD, PublicVideoPermissions.CLASSIFY, ReviewPermissions.RECORD_TOPIC);

  @LocalServerPort private int port;

  private final IdentityFixtures identities;
  private final RoleFixtures roles;
  private final TestApiClient http;
  private final List<ServiceOnlyPermissions> serviceOnly;
  // The seeded rows are what is under test; no port lists them.
  private final JdbcClient jdbc;

  @Test
  void theAdministratorRoleHoldsEveryPermissionButTheWorkersOwn() {
    // Given
    val workerOnly = new HashSet<>(WORKER_ANSWERS);
    serviceOnly.forEach(declared -> workerOnly.addAll(declared.codes()));
    val missing =
        jdbc.sql(
                "SELECT p.code FROM permission p WHERE NOT EXISTS (SELECT 1 FROM role_permission rp "
                    + "JOIN role r ON r.id = rp.role_id WHERE r.tenant_id IS NULL "
                    + "AND r.name = :role AND rp.permission = p.code)")
            .param("role", RoleFixtures.ADMINISTRATOR_ROLE)
            .query(String.class)
            .list();

    // When & Then: a new permission needs its platform-admin row in the changeset that adds it.
    assertEquals(workerOnly, Set.copyOf(missing));
  }

  @Test
  void anAdministratorTeachesAndAPlainLearnerDoesNot() throws Exception {
    // Given: no instructor grant on either account
    val administratorId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(administratorId);
    val administrator = http.login(port, administratorId);
    val learner = http.login(port, identities.nativeUser(UserStatus.ACTIVE));

    // When & Then
    for (val path : TEACHING_READS) {
      val allowed = http.request(port, "GET", path, administrator, null);
      assertEquals(HttpStatus.OK.value(), allowed.statusCode(), path + " " + allowed.body());
      assertEquals(
          HttpStatus.FORBIDDEN.value(),
          http.request(port, "GET", path, learner, null).statusCode(),
          path);
    }
    assertEquals("TEACHING", teachingStatus(administrator));
    assertEquals("AVAILABLE", teachingStatus(learner));
  }

  @Test
  void anAdministratorSeesOnlyTheirOwnClasses() throws Exception {
    // Given
    val teacher = http.login(port, identities.nativeUser(UserStatus.ACTIVE));
    http.request(port, "POST", "/api/me/teaching", teacher, null);
    val created =
        http.assertJsonBody(
            http.request(port, "POST", "/api/classes", teacher, Map.of("name", "Class 1")), 201);
    val administratorId = identities.nativeUser(UserStatus.ACTIVE);
    roles.globalAdministrator(administratorId);

    // When
    val listed = http.request(port, "GET", "/api/classes", http.login(port, administratorId), null);

    // Then
    assertEquals(HttpStatus.OK.value(), listed.statusCode(), listed.body());
    assertEquals(
        0, http.assertJsonBody(listed, 200).path("items").size(), created.path("id").asString());
  }

  private String teachingStatus(final String token) throws Exception {
    return http.assertJsonBody(http.request(port, "GET", "/api/me/teaching", token, null), 200)
        .path("status")
        .asString();
  }
}
