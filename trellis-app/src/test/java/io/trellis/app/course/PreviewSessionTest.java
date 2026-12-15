package io.trellis.app.course;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityApi;
import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.time.MutableClock;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.usecase.preview.PurgeExpiredPreviewsUseCase;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.platform.audit.AuditEventFilter;
import io.trellis.platform.audit.AuditEventStore;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@Import({CourseFixtures.class, PreviewSessionTest.MutableClockConfig.class})
@RequiredArgsConstructor
class PreviewSessionTest {
  private static final String PREVIEWS = "/api/previews";
  private static final String COURSE_TYPE = "course";
  private static final String COURSE_OWNER_ROLE = "course-owner";
  private static final String LEARNER = "LEARNER";
  private static final String INSTRUCTOR = "INSTRUCTOR";
  private static final String GRANTED_BY = "preview-test-fixture";
  private static final String PREVIEW_AGGREGATE = "PreviewSession";
  private static final int DEFAULT_MAX_ACTIVE = 3;
  private static final long MISSING_COURSE_ID = 9_000_000_000_000L;

  @LocalServerPort private int port;

  private final CourseFixtures courses;
  private final IdentityFixtures identities;
  private final IdentityApi identityApi;
  private final TestApiClient http;
  private final RoleGrantStore grants;
  private final PreviewSessionRepository previews;
  private final PurgeExpiredPreviewsUseCase purge;
  private final AuditEventStore auditEvents;
  private final MutableClock clock;

  @Test
  void courseOwnerStartsGetsAndEndsALearnerPreview() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();

    // When
    val started = start(owner.bearer(), LEARNER, course);
    val fetched = http.request(port, "GET", path(started), owner.bearer(), null);
    val ended = http.request(port, "DELETE", path(started), owner.bearer(), null);

    // Then
    assertEquals(HttpStatus.CREATED.value(), started.statusCode(), started.body());
    val view = json(started);
    assertEquals(LEARNER, view.path("audience").asString());
    assertEquals(COURSE_TYPE, view.path("resourceType").asString());
    assertEquals(course.id().toString(), view.path("resourceId").asString());
    assertEquals("PUBLISHED", view.path("contentVersion").asString());
    assertEquals(HttpStatus.OK.value(), fetched.statusCode());
    assertEquals(view.path("id").asString(), json(fetched).path("id").asString());
    assertEquals(HttpStatus.NO_CONTENT.value(), ended.statusCode());
    assertEquals(
        HttpStatus.NO_CONTENT.value(),
        http.request(port, "DELETE", path(started), owner.bearer(), null).statusCode(),
        "ending an ended preview is idempotent");
    assertEquals(
        HttpStatus.GONE.value(),
        http.request(port, "GET", path(started), owner.bearer(), null).statusCode());
  }

  @Test
  void startingTwiceForTheSameResourceReturnsTheSamePreview() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val course = owner.courses().getFirst();
    val first = start(owner.bearer(), LEARNER, course);

    // When
    val second = start(owner.bearer(), LEARNER, course);

    // Then
    assertEquals(HttpStatus.CREATED.value(), second.statusCode(), second.body());
    assertEquals(json(first).path("id").asString(), json(second).path("id").asString());
  }

  @Test
  void aUserAtTheActiveLimitCannotStartAnotherPreview() throws Exception {
    // Given
    val owner = ownerOf(courses.active(), courses.active(), courses.active(), courses.active());
    for (int index = 0; index < DEFAULT_MAX_ACTIVE; index++) {
      val opened = start(owner.bearer(), LEARNER, owner.courses().get(index));
      assertEquals(HttpStatus.CREATED.value(), opened.statusCode(), opened.body());
    }

    // When
    val refused = start(owner.bearer(), LEARNER, owner.courses().get(DEFAULT_MAX_ACTIVE));

    // Then
    assertProblem(refused, HttpStatus.CONFLICT, IdentityErrorCode.PREVIEW_NOT_ALLOWED);
  }

  @Test
  void anInstructorPreviewCannotBeStartedYet() throws Exception {
    // Given
    val owner = ownerOf(courses.active());

    // When
    val response = start(owner.bearer(), INSTRUCTOR, owner.courses().getFirst());

    // Then
    assertProblem(response, HttpStatus.CONFLICT, IdentityErrorCode.PREVIEW_NOT_ALLOWED);
  }

  @Test
  void aUserWithoutPreviewPermissionOnTheCourseGetsNotFound() throws Exception {
    // Given
    val course = courses.active();
    val stranger = jwt(UUID.randomUUID().toString(), null);

    // When
    val response = start(stranger, LEARNER, course);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void aMissingCourseGetsNotFound() throws Exception {
    // Given
    val owner = ownerOf(courses.active());

    // When
    val response = start(owner.bearer(), LEARNER, COURSE_TYPE, Long.toString(MISSING_COURSE_ID));

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void anotherUsersPreviewReadsAsNotFound() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val other = ownerOf(courses.active());
    val started = start(owner.bearer(), LEARNER, owner.courses().getFirst());

    // When
    val fetched = http.request(port, "GET", path(started), other.bearer(), null);
    val ended = http.request(port, "DELETE", path(started), other.bearer(), null);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), fetched.statusCode());
    assertEquals(HttpStatus.NOT_FOUND.value(), ended.statusCode());
    assertNull(previews.findById(id(started)).orElseThrow().endedAt(), "owner's preview untouched");
  }

  @Test
  void anUnregisteredScopeTypeIsInvalid() throws Exception {
    // Given
    val owner = ownerOf(courses.active());

    // When
    val response = start(owner.bearer(), LEARNER, "unregistered", "1");

    // Then
    assertProblem(response, HttpStatus.BAD_REQUEST, IdentityErrorCode.PREVIEW_SCOPE_INVALID);
  }

  @Test
  void anExpiredPreviewIsGone() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val started = start(owner.bearer(), LEARNER, owner.courses().getFirst());
    clock.advance(Duration.ofHours(3));

    // When
    val response = http.request(port, "GET", path(started), owner.bearer(), null);

    // Then
    assertProblem(response, HttpStatus.GONE, IdentityErrorCode.PREVIEW_NOT_ACTIVE);
  }

  @Test
  void readingAPreviewSlidesItsExpiry() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val started = start(owner.bearer(), LEARNER, owner.courses().getFirst());
    val firstExpiry = Instant.parse(json(started).path("expiresAt").asString());
    clock.advance(Duration.ofHours(1));

    // When
    val fetched = http.request(port, "GET", path(started), owner.bearer(), null);

    // Then
    val slidExpiry = Instant.parse(json(fetched).path("expiresAt").asString());
    assertEquals(firstExpiry.plus(Duration.ofHours(1)), slidExpiry);
  }

  @Test
  void logoutEndsTheCallersPreviews() throws Exception {
    // Given
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    val course = courses.active();
    grantOwner(userId, course);
    val tokens =
        identityApi.tokens(
            identityApi.login(port, identities.email(userId), IdentityFixtures.PASSWORD));
    val started = start(tokens.accessToken(), LEARNER, course);
    assertEquals(HttpStatus.CREATED.value(), started.statusCode(), started.body());

    // When
    val loggedOut = identityApi.logout(port, tokens.refreshToken());

    // Then
    assertEquals(HttpStatus.NO_CONTENT.value(), loggedOut.statusCode());
    assertNotNull(previews.findById(id(started)).orElseThrow().endedAt());
  }

  @Test
  void startAndEndWriteAuditRows() throws Exception {
    // Given
    val owner = ownerOf(courses.active());
    val started = start(owner.bearer(), LEARNER, owner.courses().getFirst());

    // When
    http.request(port, "DELETE", path(started), owner.bearer(), null);

    // Then
    val rows =
        auditEvents.page(
            new AuditEventFilter(PREVIEW_AGGREGATE, Long.toString(id(started)), null, null, null),
            null,
            50);
    assertEquals(
        List.of("preview.ended", "preview.started"),
        rows.items().stream().map(event -> event.action()).sorted().toList());
  }

  @Test
  void purgeRemovesEndedAndExpiredPreviewsAndKeepsActiveOnes() throws Exception {
    // Given
    val owner = ownerOf(courses.active(), courses.active(), courses.active());
    val ended = start(owner.bearer(), LEARNER, owner.courses().get(0));
    http.request(port, "DELETE", path(ended), owner.bearer(), null);
    val expired = start(owner.bearer(), LEARNER, owner.courses().get(1));
    clock.advance(Duration.ofDays(2));
    val active = start(owner.bearer(), LEARNER, owner.courses().get(2));

    // When
    val removed = purge.execute(RequestContext.system("preview-test", clock), 1000);

    // Then
    assertTrue(removed >= 2);
    assertTrue(previews.findById(id(ended)).isEmpty());
    assertTrue(previews.findById(id(expired)).isEmpty());
    assertTrue(previews.findById(id(active)).isPresent());
  }

  private HttpResponse<String> start(
      final String bearer, final String audience, final Course course) throws Exception {
    return start(bearer, audience, COURSE_TYPE, course.id().toString());
  }

  private HttpResponse<String> start(
      final String bearer,
      final String audience,
      final String resourceType,
      final String resourceId)
      throws Exception {
    return http.request(
        port,
        "POST",
        PREVIEWS,
        bearer,
        Map.of("audience", audience, "resourceType", resourceType, "resourceId", resourceId));
  }

  private Owner ownerOf(final Course... owned) {
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    for (val course : owned) {
      grantOwner(userId, course);
    }
    // No role claim: the preview permission comes only from the persisted course-owner grant.
    return new Owner(jwt(subject, null), List.of(owned));
  }

  private void grantOwner(final Long userId, final Course course) {
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    userId,
                    GrantSubjectType.USER,
                    COURSE_OWNER_ROLE,
                    ResourceScope.of(COURSE_TYPE, course.id().toString()),
                    clock.instant(),
                    GRANTED_BY,
                    null));
  }

  private JsonNode json(final HttpResponse<String> response) {
    return http.assertJsonBody(response, response.statusCode());
  }

  private long id(final HttpResponse<String> started) {
    return Long.parseLong(json(started).path("id").asString());
  }

  private String path(final HttpResponse<String> started) {
    return PREVIEWS + "/" + id(started);
  }

  private void assertProblem(
      final HttpResponse<String> response, final HttpStatus status, final IdentityErrorCode code) {
    assertEquals(status.value(), response.statusCode(), response.body());
    assertEquals(code.code(), json(response).path("code").asString());
  }

  private record Owner(String bearer, List<Course> courses) {}

  @TestConfiguration(proxyBeanMethods = false)
  static class MutableClockConfig {
    @Bean
    @Primary
    MutableClock mutableClock() {
      return new MutableClock(Instant.parse("2026-12-15T10:00:00Z"));
    }
  }
}
