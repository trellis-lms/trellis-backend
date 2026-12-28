package io.trellis.app.classroom;

import static io.trellis.app.classroom.ClassroomApi.CLASSES;
import static io.trellis.app.classroom.ClassroomApi.classPath;
import static io.trellis.app.classroom.ClassroomApi.details;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.classroom.ClassroomApi.Person;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.app.support.TestJwtIssuer;
import io.trellis.classroom.application.teachingclass.port.ClassInviteRepository;
import io.trellis.classroom.domain.teachingclass.model.ClassInvite;
import io.trellis.classroom.domain.teachingclass.value.InviteCode;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.web.rest.dto.authorization.RoleGrantRequest;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Classes of one teacher against real HTTP and PostgreSQL. */
@SecurityTestContext
@RequiredArgsConstructor
class ClassApiTest {
  private static final String ADMIN_ROLE = "platform-admin";
  private static final String TEACHER_ROLE = "instructor";

  @LocalServerPort private int port;
  private final TestApiClient http;
  private final IdentityFixtures identities;
  private final ClassInviteRepository inviteRepository;
  private final JdbcClient jdbc;
  private final Clock clock;
  private ClassroomApi api;

  @BeforeEach
  void createDriver() {
    api = new ClassroomApi(http, identities, port);
  }

  @Test
  void anotherTeacherAndAStudentCannotReachAClass() throws Exception {
    // Given
    val owner = api.teacher();
    val other = api.teacher();
    val student = api.student();
    val created = api.createClass(owner, "Tiếng Anh giao tiếp");
    val path = classPath(created);

    // When & Then
    assertEquals(404, api.get(other, path).statusCode());
    assertEquals(404, api.put(other, path, 1, details("Taken", null)).statusCode());
    assertEquals(404, api.postIfMatch(other, path + "/archive", 1).statusCode());
    assertEquals(0, api.json(api.get(other, CLASSES), 200).path("items").size());
    assertEquals(403, api.get(student, path).statusCode());
    assertEquals(403, api.post(student, CLASSES, details("Mine", null)).statusCode());
    assertEquals(401, api.get(null, path).statusCode());
    val read = api.json(api.get(owner, path), 200);
    assertEquals("Tiếng Anh giao tiếp", read.path("name").asString());
    assertEquals(1, read.path("version").asLong());
    assertFalse(read.path("archived").asBoolean());
  }

  @Test
  void anEditWithAStaleVersionIsRefusedAndChangesNothing() throws Exception {
    // Given
    val teacher = api.teacher();
    val path = classPath(api.createClass(teacher, "Lớp gốc"));
    api.json(api.put(teacher, path, 1, details("Lớp A", null)), 200);

    // When
    val stale = api.put(teacher, path, 1, details("Lớp B", null));

    // Then
    assertEquals(412, stale.statusCode());
    val read = api.json(api.get(teacher, path), 200);
    assertEquals("Lớp A", read.path("name").asString());
    assertEquals(2, read.path("version").asLong());
  }

  @Test
  void namesAndDescriptionsAreCheckedAtTheirLimits() throws Exception {
    // Given
    val teacher = api.teacher();
    val longest = "a".repeat(120);
    val emojiName = "🎓".repeat(120);

    // When
    val tooLong = api.post(teacher, CLASSES, details("a".repeat(121), null));
    val blank = api.post(teacher, CLASSES, details("   ", null));
    val missing = api.post(teacher, CLASSES, Map.of("description", "x"));
    val longDescription = api.post(teacher, CLASSES, details("ok", "d".repeat(1001)));
    val atLimit = api.post(teacher, CLASSES, details("  " + longest + "  ", "d".repeat(1000)));
    val emoji = api.post(teacher, CLASSES, details(emojiName, null));

    // Then
    assertEquals(400, tooLong.statusCode());
    assertEquals(400, blank.statusCode());
    assertEquals(400, missing.statusCode());
    assertEquals(400, longDescription.statusCode());
    assertEquals(longest, api.json(atLimit, 201).path("name").asString());
    assertEquals(emojiName, api.json(emoji, 201).path("name").asString());
    assertEquals(2, api.json(api.get(teacher, CLASSES), 200).path("items").size());
  }

  @Test
  void archivingRevokesPendingCodesAndMakesTheClassReadOnlyUntilRestored() throws Exception {
    // Given
    val teacher = api.teacher();
    val created = api.createClass(teacher, "Lớp lưu trữ");
    val path = classPath(created);
    val pending = pendingInvite(created.path("id").asLong(), teacher.id());

    // When
    val archived = api.json(api.postIfMatch(teacher, path + "/archive", 1), 200);
    val editWhileArchived = api.put(teacher, path, 2, details("Lớp đổi tên", null));
    val restored = api.json(api.postIfMatch(teacher, path + "/restore", 2), 200);

    // Then
    assertTrue(archived.path("archived").asBoolean());
    assertEquals(0, archived.path("openInviteCount").asLong());
    assertEquals("REVOKED", stateOf(pending));
    assertEquals(409, editWhileArchived.statusCode());
    assertFalse(restored.path("archived").asBoolean());
    assertEquals("REVOKED", stateOf(pending));
    assertEquals(
        1,
        api.json(api.get(teacher, CLASSES + "?archived=false"), 200)
            .path("totals")
            .path("activeClasses")
            .asLong());
  }

  @Test
  void aNewAccountCannotCreateAClassUntilAnAdministratorMakesItATeacher() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    val before = new Person(userId, http.login(port, userId));
    val admin = TestJwtIssuer.jwt(UUID.randomUUID().toString(), ADMIN_ROLE);

    // When
    val refused = api.post(before, CLASSES, details("Lớp đầu tiên", null));
    val grant =
        http.request(
            port,
            "POST",
            "/api/platform/role-grants",
            admin,
            new RoleGrantRequest(
                GrantSubjectType.USER,
                userId.toString(),
                TEACHER_ROLE,
                ResourceScope.GLOBAL,
                ResourceScope.GLOBAL,
                null),
            Map.of("Idempotency-Key", UUID.randomUUID().toString()));
    val after = new Person(userId, http.login(port, userId));
    val accepted = api.post(after, CLASSES, details("Lớp đầu tiên", null));

    // Then
    assertEquals(403, refused.statusCode());
    assertEquals(201, grant.statusCode(), grant.body());
    assertEquals(201, accepted.statusCode());
  }

  @Test
  void creatingAndJoiningAClassGrantsNothing() throws Exception {
    // Given
    val teacher = api.teacher();
    val student = api.student();
    val other = api.createClass(api.teacher(), "Somebody else's");
    val teacherBefore = capabilities(teacher);
    val studentBefore = capabilities(student);
    val grantsBefore = grantsOf(teacher.id(), student.id());

    // When
    val created = api.createClass(teacher, "Mine");
    api.json(api.accept(student, api.inviteCode(teacher, created)), 200);

    // Then
    assertEquals(teacherBefore, capabilities(teacher));
    assertEquals(studentBefore, capabilities(student));
    assertEquals(grantsBefore, grantsOf(teacher.id(), student.id()));
    for (val person : List.of(teacher, student)) {
      for (val path :
          List.of("/api/admin/users", "/api/platform/role-grants", "/api/platform/audit-events")) {
        assertEquals(403, api.get(person, path).statusCode(), path);
      }
    }
    assertEquals(404, api.get(teacher, classPath(other)).statusCode());
    assertEquals(403, api.get(student, classPath(created)).statusCode());
  }

  private String capabilities(final Person person) throws Exception {
    return api.json(api.get(person, "/api/auth/me"), 200).path("permissions").toString();
  }

  private int grantsOf(final Long teacherId, final Long studentId) {
    return jdbc.sql("SELECT count(*) FROM role_grant WHERE user_id IN (?, ?)")
        .param(teacherId)
        .param(studentId)
        .query(Integer.class)
        .single();
  }

  /** Invite codes have no endpoint in this step, so one is made through the module's port. */
  private Long pendingInvite(final Long classId, final Long teacherId) {
    val now = clock.instant();
    return identities
        .tx()
        .execute(
            tx ->
                inviteRepository
                    .create(
                        classId,
                        InviteCode.random(new SecureRandom()),
                        now.plus(ClassInvite.LIFETIME),
                        teacherId,
                        now)
                    .orElseThrow()
                    .id());
  }

  /** The state has no read endpoint in this step either. */
  private String stateOf(final Long inviteId) {
    return jdbc.sql("SELECT state FROM teaching_class_invite WHERE id = :id")
        .param("id", inviteId)
        .query(String.class)
        .single();
  }
}
