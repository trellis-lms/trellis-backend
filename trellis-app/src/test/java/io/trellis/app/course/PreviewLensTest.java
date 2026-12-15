package io.trellis.app.course;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.common.preview.PreviewLens;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.api.security.CoursePermissions;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.platform.events.outbox.OutboxMessage;
import io.trellis.platform.events.outbox.OutboxWriter;
import io.trellis.platform.security.authz.GrantSubjectType;
import io.trellis.platform.security.authz.PreviewLensResolver;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@Import({CourseFixtures.class, PreviewSessionTest.MutableClockConfig.class})
@RequiredArgsConstructor
class PreviewLensTest {
  private static final String PREVIEWS = "/api/previews";
  private static final String COURSES = "/api/courses";
  private static final String GRAPHQL = "/api/graphql";
  private static final String COURSE_TYPE = "course";
  private static final String COURSE_OWNER_ROLE = "course-owner";
  private static final String PREVIEW_ONLY_ROLE = "preview-only-fixture";
  private static final String GRANTED_BY = "preview-lens-test-fixture";
  private static final String NO_STORE = "private, no-store";

  @LocalServerPort private int port;

  private final CourseFixtures courses;
  private final IdentityFixtures identities;
  private final IdentityApi identityApi;
  private final TestApiClient http;
  private final RoleGrantStore grants;
  private final PreviewSessionRepository previews;
  private final AuthorizationService authorization;
  private final PreviewLensResolver lensResolver;
  private final OutboxWriter outbox;
  private final JdbcClient jdbc;
  private final MutableClock clock;

  @Test
  void ownerReadsThePreviewedCourseThroughALearnerLens() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);

    // When
    val response = get(owner.bearer(), coursePath(course), preview);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(course.code().value(), json(response).path("code").asString());
  }

  @Test
  void anotherCourseIsNotFoundUnderTheLens() throws Exception {
    // Given
    val owner = ownerOf(courses.active(), courses.active());
    val previewed = owner.courses().get(0);
    val other = owner.courses().get(1);
    val preview = startPreview(owner.bearer(), previewed);

    // When
    val response = get(owner.bearer(), coursePath(other), preview);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void aListUnderTheLensShowsNoCourses() throws Exception {
    // Given
    val owner = ownerOf(courses.active(), courses.active());
    val preview = startPreview(owner.bearer(), owner.courses().getFirst());

    // When
    val response = get(owner.bearer(), COURSES + "?first=50", preview);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(0, json(response).path("items").size());
  }

  @Test
  void aLensNeverGrantsAPermissionTheCallerLacks() throws Exception {
    // Given: the learner role holds course:read, this caller's own role at the course does not
    val course = courses.active();
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    grantPreviewOnly(userId, course);
    val bearer = jwt(subject, null);
    val preview = startPreview(bearer, course);

    // When
    val response = get(bearer, coursePath(course), preview);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void courseManageIsDeniedUnderTheLearnerLensEvenForTheOwner() {
    // Given
    val course = courses.active();
    val userId = identities.externalUser(UUID.randomUUID().toString());
    grantOwner(userId, course);
    val scope = ResourceScope.of(COURSE_TYPE, course.id().toString());
    val manage = PermissionRequirement.anyOf(CoursePermissions.MANAGE);
    val read = PermissionRequirement.anyOf(CoursePermissions.READ);
    val unlensed = contextOf(userId);
    val lensed = unlensed.withPreview(lensOf(1L, scope));

    // When & Then
    assertTrue(authorization.decide(unlensed, manage, scope).allowed(), "owner manages");
    assertFalse(authorization.decide(lensed, manage, scope).allowed());
    assertTrue(authorization.decide(lensed, read, scope).allowed(), "learner role reads");
  }

  @Test
  void anUnsafeMethodUnderALensIsReadOnlyAndEndingThePreviewStillWorks() throws Exception {
    // Given
    val owner = ownerOf(courses.draft());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);

    // When
    val write =
        http.request(
            port,
            "POST",
            coursePath(course) + "/activate",
            owner.bearer(),
            null,
            lensHeader(preview));
    val ended =
        http.request(
            port, "DELETE", PREVIEWS + "/" + preview, owner.bearer(), null, lensHeader(preview));

    // Then
    assertProblem(write, HttpStatus.FORBIDDEN, PlatformErrorCode.PREVIEW_READ_ONLY.code());
    assertEquals(HttpStatus.NO_CONTENT.value(), ended.statusCode(), ended.body());
    assertNotNull(previews.findById(preview).orElseThrow().endedAt());
  }

  @Test
  void anExpiredLensIsGone() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);
    clock.advance(Duration.ofHours(3));

    // When
    val response = get(owner.bearer(), coursePath(course), preview);

    // Then
    assertNotActive(response);
  }

  @Test
  void anEndedLensIsGone() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);
    http.request(port, "DELETE", PREVIEWS + "/" + preview, owner.bearer(), null);

    // When
    val response = get(owner.bearer(), coursePath(course), preview);

    // Then
    assertNotActive(response);
  }

  @Test
  void anotherUsersPreviewIdIsGone() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val other = ownerOf(courses.active());
    val preview = startPreview(owner.bearer(), owner.courses().getFirst());

    // When
    val response = get(other.bearer(), coursePath(other.courses().getFirst()), preview);

    // Then
    assertNotActive(response);
  }

  @Test
  void aLensIsGoneOnceTheUserIsNoLongerActive() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val preview = startPreview(owner.bearer(), owner.courses().getFirst());
    jdbc.sql("UPDATE users SET status = :status WHERE id = :id")
        .param("status", UserStatus.DISABLED.name())
        .param("id", owner.userId())
        .update();

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> lensResolver.resolve(contextOf(owner.userId()), Long.toString(preview)));

    // Then
    assertEquals(IdentityErrorCode.PREVIEW_NOT_ACTIVE, failure.errorCode());
  }

  @Test
  void aLensIsGoneOnceTheOwnerGrantIsRevoked() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);
    owner.grants().forEach(grant -> grants.revoke(grant.id()));

    // When
    val response = get(owner.bearer(), coursePath(course), preview);

    // Then
    assertNotActive(response);
  }

  @Test
  void aLensFromAnotherLoginSessionIsGone() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    val course = courses.active();
    grantOwner(userId, course);
    val first = nativeLogin(userId);
    val second = nativeLogin(userId);
    val preview = startPreview(first, course);

    // When
    val sameLogin = get(first, coursePath(course), preview);
    val otherLogin = get(second, coursePath(course), preview);

    // Then
    assertEquals(HttpStatus.OK.value(), sameLogin.statusCode(), sameLogin.body());
    assertNotActive(otherLogin);
  }

  @Test
  void aPreviewStartedByANativeLoginRecordsItsSessionAndAnExternalOneDoesNot() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    val nativeCourse = courses.active();
    grantOwner(userId, nativeCourse);
    val external = ownerOf(courses.active());

    // When
    val nativePreview = startPreview(nativeLogin(userId), nativeCourse);
    val externalPreview = startPreview(external.bearer(), external.courses().getFirst());

    // Then
    assertNotNull(previews.findById(nativePreview).orElseThrow().userSessionId());
    assertNull(previews.findById(externalPreview).orElseThrow().userSessionId());
  }

  @Test
  void anOutboxAppendUnderALensIsForbidden() {
    // Given
    val userId = identities.externalUser(UUID.randomUUID().toString());
    val lensed = contextOf(userId).withPreview(lensOf(1L, ResourceScope.of(COURSE_TYPE, "1")));
    val message = OutboxMessage.of("preview.test", "PreviewTest", "1", Map.of());

    // When
    val failure =
        assertThrows(
            TrellisException.class,
            () -> identities.tx().execute(status -> outbox.append(lensed, message)));

    // Then
    assertEquals(PlatformErrorCode.PREVIEW_SIDE_EFFECT_FORBIDDEN, failure.errorCode());
  }

  @Test
  void aLensResponseIsNeverCached() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val preview = startPreview(owner.bearer(), course);

    // When
    val response = get(owner.bearer(), coursePath(course), preview);

    // Then
    assertEquals(NO_STORE, response.headers().firstValue(HttpHeaders.CACHE_CONTROL).orElse(null));
  }

  @Test
  void theSameRequestWithoutTheHeaderBehavesAsBefore() throws Exception {
    // Given
    val owner = ownerOf(courses.active(), courses.active());
    val course = owner.courses().get(1);
    startPreview(owner.bearer(), owner.courses().getFirst());

    // When
    val detail = http.request(port, "GET", coursePath(course), owner.bearer(), null);
    val list = http.request(port, "GET", COURSES + "?first=50", owner.bearer(), null);
    val write = http.request(port, "POST", coursePath(course) + "/activate", owner.bearer(), null);

    // Then
    assertEquals(HttpStatus.OK.value(), detail.statusCode(), detail.body());
    assertNotEquals(NO_STORE, detail.headers().firstValue(HttpHeaders.CACHE_CONTROL).orElse(null));
    assertEquals(2, json(list).path("items").size());
    assertNotEquals(HttpStatus.FORBIDDEN.value(), write.statusCode(), write.body());
  }

  @Test
  void theLensAlsoWorksThroughGraphQl() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val preview = startPreview(owner.bearer(), owner.courses().getFirst());

    // When
    val live = graphQl(owner.bearer(), Long.toString(preview));
    clock.advance(Duration.ofHours(3));
    val expired = graphQl(owner.bearer(), Long.toString(preview));

    // Then
    assertEquals(HttpStatus.OK.value(), live.statusCode(), live.body());
    assertEquals(NO_STORE, live.headers().firstValue(HttpHeaders.CACHE_CONTROL).orElse(null));
    assertNotActive(expired);
  }

  private HttpResponse<String> graphQl(final String bearer, final String preview) throws Exception {
    return http.request(
        port,
        "POST",
        GRAPHQL,
        bearer,
        Map.of("query", "{ ping }"),
        Map.of(HttpHeaderNames.PREVIEW_SESSION, preview));
  }

  private HttpResponse<String> get(final String bearer, final String path, final long preview)
      throws Exception {
    return http.request(port, "GET", path, bearer, null, lensHeader(preview));
  }

  private static Map<String, String> lensHeader(final long preview) {
    return Map.of(HttpHeaderNames.PREVIEW_SESSION, Long.toString(preview));
  }

  private long startPreview(final String bearer, final Course course) throws Exception {
    val response =
        http.request(
            port,
            "POST",
            PREVIEWS,
            bearer,
            Map.of(
                "audience",
                PreviewAudience.LEARNER.name(),
                "resourceType",
                COURSE_TYPE,
                "resourceId",
                course.id().toString()));
    assertEquals(HttpStatus.CREATED.value(), response.statusCode(), response.body());
    return Long.parseLong(json(response).path("id").asString());
  }

  private String nativeLogin(final Long userId) throws Exception {
    return identityApi
        .tokens(identityApi.login(port, identities.email(userId), IdentityFixtures.PASSWORD))
        .accessToken();
  }

  private String coursePath(final Course course) {
    return COURSES + "/" + course.code().value();
  }

  private Owner ownerOf(final Course... owned) {
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    val granted = Arrays.stream(owned).map(course -> grantOwner(userId, course)).toList();
    // No role claim: permissions come only from the persisted course-owner grants.
    return new Owner(jwt(subject, null), userId, List.of(owned), granted);
  }

  private RoleGrant grantOwner(final Long userId, final Course course) {
    return grantRole(userId, COURSE_OWNER_ROLE, course);
  }

  private RoleGrant grantRole(final Long userId, final String role, final Course course) {
    return identities
        .tx()
        .execute(
            status ->
                grants.grant(
                    userId,
                    GrantSubjectType.USER,
                    role,
                    ResourceScope.of(COURSE_TYPE, course.id().toString()),
                    clock.instant(),
                    GRANTED_BY,
                    null));
  }

  /** A role that may start a preview and nothing else, to show the lens cannot add course:read. */
  private void grantPreviewOnly(final Long userId, final Course course) {
    jdbc.sql(
            "INSERT INTO role (tenant_id, name, created_at) VALUES (NULL, :name, CURRENT_TIMESTAMP)"
                + " ON CONFLICT DO NOTHING")
        .param("name", PREVIEW_ONLY_ROLE)
        .update();
    jdbc.sql(
            "INSERT INTO role_permission (role_id, permission)"
                + " SELECT id, :permission FROM role WHERE tenant_id IS NULL AND name = :name"
                + " ON CONFLICT DO NOTHING")
        .param("permission", CoursePermissions.PREVIEW)
        .param("name", PREVIEW_ONLY_ROLE)
        .update();
    grantRole(userId, PREVIEW_ONLY_ROLE, course);
  }

  private RequestContext contextOf(final Long userId) {
    return RequestContext.builder()
        .actor(Actor.user(userId.toString(), Set.of(), Set.of()))
        .correlationId("preview-lens-test-" + UUID.randomUUID())
        .requestTime(clock.instant())
        .build();
  }

  private static PreviewLens lensOf(final long id, final ResourceScope scope) {
    return new PreviewLens(id, PreviewAudience.LEARNER, scope, PreviewContentVersion.PUBLISHED);
  }

  private JsonNode json(final HttpResponse<String> response) {
    return http.assertJsonBody(response, response.statusCode());
  }

  private void assertNotActive(final HttpResponse<String> response) {
    assertProblem(response, HttpStatus.GONE, IdentityErrorCode.PREVIEW_NOT_ACTIVE.code());
  }

  private void assertProblem(
      final HttpResponse<String> response, final HttpStatus status, final String code) {
    assertEquals(status.value(), response.statusCode(), response.body());
    assertEquals(code, json(response).path("code").asString());
  }

  private record Owner(String bearer, Long userId, List<Course> courses, List<RoleGrant> grants) {}
}
