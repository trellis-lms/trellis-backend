package io.trellis.app.security;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.AuditProbe;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.RoleFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.assessment.api.security.AssessmentScopes;
import io.trellis.assessment.application.port.ItemSetRepository;
import io.trellis.assessment.domain.model.ItemSet;
import io.trellis.assessment.domain.model.ItemSetDescription;
import io.trellis.common.id.ReferenceCodeGenerator;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantFilter;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.web.rest.dto.authorization.RoleGrantRequest;
import io.trellis.learningcontent.api.security.CourseScopes;
import io.trellis.learningcontent.application.course.port.CourseRepository;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.learningcontent.domain.course.model.CourseDetails;
import io.trellis.learningcontent.domain.course.value.CourseCode;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventStore;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Clock;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.json.JsonMapper;

@SecurityTestContext
@Import(RoleGrantApi.class)
@RequiredArgsConstructor
class RoleGrantTargetValidationTest {
  @LocalServerPort private int port;

  private final RoleGrantApi api;
  private final IdentityFixtures identities;
  private final JdbcClient jdbc;
  private final RoleGrantStore roleGrantStore;
  private final CourseRepository courseRepository;
  private final ItemSetRepository itemSetRepository;
  private final JsonMapper jsonMapper;
  private final Clock clock;
  private final AuditProbe auditProbe;
  private final AuditEventStore auditEventStore;

  @Test
  void shouldRecordRejectedTargetWithoutSuccessfulGrantAudit() throws Exception {
    // Given
    val request = globalRequest(GrantSubjectType.USER, Long.MAX_VALUE + "");

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    val correlationId = response.headers().firstValue("X-Correlation-Id").orElseThrow();
    val rejection = auditProbe.securityEvent(correlationId);
    assertEquals("REJECTED", rejection.get("outcome"));
    assertEquals("GRANT_SUBJECT_NOT_FOUND", rejection.get("error_code"));
    val successes =
        auditEventStore.page(
            new AuditEventFilter(null, null, "platform.role-grant.granted", null, null), null, 50);
    assertTrue(
        successes.items().stream().noneMatch(event -> correlationId.equals(event.correlationId())));
  }

  @Test
  void shouldRejectMissingNativeSubjectWithoutPersistingGrant() throws Exception {
    // Given
    val request = globalRequest(GrantSubjectType.USER, Long.MAX_VALUE + "");

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    assertEquals(
        "GRANT_SUBJECT_NOT_FOUND", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @ParameterizedTest
  @EnumSource(UserStatus.class)
  void shouldAllowExistingNativeSubjectRegardlessOfAccountStatus(final UserStatus status)
      throws Exception {
    // Given
    val subject = identities.nativeUser(status);
    val request = globalRequest(GrantSubjectType.USER, subject.toString());

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.CREATED.value(), response.statusCode());
    assertEquals(subject.toString(), api.body(response).subjectId());
    assertEquals(1, roleGrantStore.page(filter(request), null, 50).items().size());
  }

  @ParameterizedTest
  @EnumSource(GrantSubjectType.class)
  void shouldAllowAnExternalSubjectOnceItHasSignedIn(final GrantSubjectType type) throws Exception {
    // Given
    val subject = externalSubject(type);
    val request = globalRequest(type, subject);
    val nativeCount = nativeAccounts();

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.CREATED.value(), response.statusCode());
    assertEquals(subject, api.body(response).subjectId());
    assertEquals(type, api.body(response).subjectType());
    assertEquals(nativeCount, nativeAccounts());
    assertEquals(1, roleGrantStore.page(filter(request), null, 50).items().size());
  }

  @ParameterizedTest
  @MethodSource("malformedSubjects")
  void shouldRejectAMalformedSubject(final GrantSubjectType type, final String subject)
      throws Exception {
    // Given
    val request = globalRequest(type, subject);

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode());
    assertEquals(
        "INVALID_GRANT_SUBJECT", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @ParameterizedTest
  @EnumSource(GrantSubjectType.class)
  void shouldRejectASubjectWhoseTypeDiffersFromTheUsersType(final GrantSubjectType statedType)
      throws Exception {
    // Given
    val otherType =
        statedType == GrantSubjectType.USER ? GrantSubjectType.SERVICE : GrantSubjectType.USER;
    val request = globalRequest(statedType, existingSubject(otherType));

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode());
    assertEquals(
        "INVALID_GRANT_SUBJECT", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @Test
  void shouldAllowGrantForExistingCourse() throws Exception {
    // Given
    val course = createCourse();
    val request = courseRequest(course.id().toString());

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.CREATED.value(), response.statusCode());
    assertEquals(CourseScopes.COURSE, api.body(response).scopeType());
    assertEquals(course.id().toString(), api.body(response).scopeId());
    assertEquals(1, roleGrantStore.page(filter(request), null, 50).items().size());
  }

  @Test
  void shouldRejectMissingCourseWithoutPersistingGrant() throws Exception {
    // Given
    val request = courseRequest(Long.MAX_VALUE + "");

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    assertEquals(
        "GRANT_RESOURCE_NOT_FOUND", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  /**
   * A registered scope type reaches the existence check (404); an unregistered one stops at the
   * scope check (400, see {@code shouldRejectUnsupportedOrPartialGlobalScope}). The class scope has
   * no aggregate yet, so no id resolves.
   */
  @Test
  void shouldRecogniseTheClassScopeTypeButFindNoResource() throws Exception {
    // Given
    val request = scopedRequest(AssessmentScopes.CLASS, "1");

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    assertEquals(
        "GRANT_RESOURCE_NOT_FOUND", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @Test
  void shouldAllowGrantForExistingItemSet() throws Exception {
    // Given
    val itemSet = createItemSet();
    val request = scopedRequest(AssessmentScopes.ITEM_SET, itemSet.id().toString());

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.CREATED.value(), response.statusCode());
    assertEquals(AssessmentScopes.ITEM_SET, api.body(response).scopeType());
    assertEquals(itemSet.id().toString(), api.body(response).scopeId());
    assertEquals(1, roleGrantStore.page(filter(request), null, 50).items().size());
  }

  @Test
  void shouldRejectMissingItemSetWithoutPersistingGrant() throws Exception {
    // Given
    val request = scopedRequest(AssessmentScopes.ITEM_SET, Long.MAX_VALUE + "");

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode());
    assertEquals(
        "GRANT_RESOURCE_NOT_FOUND", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @ParameterizedTest
  @MethodSource("invalidScopes")
  void shouldRejectUnsupportedOrPartialGlobalScope(final String scopeType, final String scopeId)
      throws Exception {
    // Given
    val request =
        new RoleGrantRequest(
            GrantSubjectType.USER,
            externalSubject(GrantSubjectType.USER),
            RoleFixtures.READER_ROLE,
            scopeType,
            scopeId,
            null);

    // When
    val response = api.grant(port, administrator(), UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.statusCode());
    assertEquals(
        "INVALID_GRANT_SCOPE", jsonMapper.readTree(response.body()).path("code").asString());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  @Test
  void shouldAuthorizeCallerBeforeCheckingTargetExistence() throws Exception {
    // Given
    val request = globalRequest(GrantSubjectType.USER, UUID.randomUUID().toString());
    val reader = jwt(UUID.randomUUID().toString(), RoleFixtures.READER_ROLE);

    // When
    val response = api.grant(port, reader, UUID.randomUUID().toString(), request);

    // Then
    assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode());
    assertTrue(roleGrantStore.page(filter(request), null, 50).items().isEmpty());
  }

  private Course createCourse() {
    val draft =
        Course.draft(
            CourseCode.generate(new ReferenceCodeGenerator(CourseCode.PREFIX)),
            new CourseDetails("Grant target", "Existing course resource"),
            null,
            clock.instant());
    return identities.tx().execute(status -> courseRepository.create(draft));
  }

  private ItemSet createItemSet() {
    val draft =
        ItemSet.draft(
            new ItemSetDescription("Grant target", null, null),
            identities.nativeUser(UserStatus.ACTIVE),
            clock.instant());
    return identities.tx().execute(status -> itemSetRepository.create(draft));
  }

  private RoleGrantRequest scopedRequest(final String scopeType, final String resourceId) {
    return new RoleGrantRequest(
        GrantSubjectType.USER,
        externalSubject(GrantSubjectType.USER),
        RoleFixtures.READER_ROLE,
        scopeType,
        resourceId,
        null);
  }

  private RoleGrantRequest courseRequest(final String resourceId) {
    return new RoleGrantRequest(
        GrantSubjectType.USER,
        externalSubject(GrantSubjectType.USER),
        RoleFixtures.READER_ROLE,
        CourseScopes.COURSE,
        resourceId,
        null);
  }

  private RoleGrantRequest globalRequest(final GrantSubjectType type, final String subject) {
    return new RoleGrantRequest(
        type, subject, RoleFixtures.READER_ROLE, ResourceScope.GLOBAL, ResourceScope.GLOBAL, null);
  }

  private RoleGrantFilter filter(final RoleGrantRequest request) {
    return new RoleGrantFilter(
        request.subjectType(),
        numeric(request.subjectId()),
        request.role(),
        request.scopeType(),
        request.scopeId());
  }

  private String administrator() {
    return jwt(UUID.randomUUID().toString(), RoleFixtures.ADMINISTRATOR_ROLE);
  }

  /** The id of a user that has signed in through the identity provider, as the API names it. */
  private String externalSubject(final GrantSubjectType type) {
    val subject = UUID.randomUUID().toString();
    return switch (type) {
      case USER -> identities.externalUser(subject).toString();
      case SERVICE -> identities.externalService(subject).toString();
    };
  }

  private String existingSubject(final GrantSubjectType type) {
    return switch (type) {
      case USER -> identities.nativeUser(UserStatus.ACTIVE).toString();
      case SERVICE -> identities.serviceUser().toString();
    };
  }

  /** A filter cannot hold text, so a subject that is not an id matches nothing. */
  private static Long numeric(final String subject) {
    try {
      return Long.valueOf(subject);
    } catch (NumberFormatException notAnId) {
      return -1L;
    }
  }

  private static Stream<Arguments> malformedSubjects() {
    return Stream.of(
        Arguments.of(GrantSubjectType.USER, "unqualified-subject"),
        Arguments.of(GrantSubjectType.USER, "0"),
        Arguments.of(GrantSubjectType.USER, "-5"),
        Arguments.of(GrantSubjectType.SERVICE, "oidc-service:" + "a".repeat(64)));
  }

  private static Stream<Arguments> invalidScopes() {
    return Stream.of(
        Arguments.of(ResourceScope.GLOBAL, UUID.randomUUID().toString()),
        Arguments.of(CourseScopes.COURSE, ResourceScope.GLOBAL),
        Arguments.of("unregistered", UUID.randomUUID().toString()));
  }

  /**
   * Native accounts are the ones with a login email. The administrator's own token provisions an
   * external row on its first request, so counting every user would also count that.
   */
  private long nativeAccounts() {
    return jdbc.sql("SELECT count(*) FROM users WHERE email IS NOT NULL")
        .query(Long.class)
        .single();
  }
}
