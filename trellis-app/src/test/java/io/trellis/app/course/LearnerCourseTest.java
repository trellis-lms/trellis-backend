package io.trellis.app.course;

import static io.trellis.app.support.TestJwtIssuer.jwt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.http.HttpHeaderNames;
import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.preview.PreviewContentVersion;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

@SecurityTestContext
@Import(CourseFixtures.class)
@RequiredArgsConstructor
class LearnerCourseTest {
  private static final String LEARN_COURSES = "/api/learn/courses/";
  private static final String PREVIEWS = "/api/previews";
  private static final String COURSE_TYPE = "course";
  private static final String COURSE_OWNER_ROLE = "course-owner";
  private static final String GRANTED_BY = "learner-course-test-fixture";
  private static final Set<String> LEARNER_FIELDS =
      Set.of("id", "code", "name", "description", "activatedAt");

  @LocalServerPort private int port;

  private final CourseFixtures courses;
  private final IdentityFixtures identities;
  private final TestApiClient http;
  private final RoleGrantStore grants;
  private final Clock clock;

  @Test
  void ownerWithADraftLensReadsTheDraft() throws Exception {
    // Given
    val course = courses.draft();
    val owner = ownerOf(course);
    val preview = startPreview(owner, course, PreviewContentVersion.DRAFT);

    // When
    val response = get(owner, course, preview);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
    assertEquals(course.code().value(), json(response).path("code").asString());
  }

  @Test
  void ownerWithAPublishedLensOnANeverPublishedCourseGetsNotFound() throws Exception {
    // Given
    val course = courses.draft();
    val owner = ownerOf(course);
    val preview = startPreview(owner, course, PreviewContentVersion.PUBLISHED);

    // When
    val response = get(owner, course, preview);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void ownerWithAPublishedLensReadsAnActiveCourse() throws Exception {
    // Given
    val course = courses.active();
    val owner = ownerOf(course);
    val preview = startPreview(owner, course, PreviewContentVersion.PUBLISHED);

    // When
    val response = get(owner, course, preview);

    // Then
    assertEquals(HttpStatus.OK.value(), response.statusCode(), response.body());
  }

  @Test
  void ownerWithoutALensDoesNotSeeTheirDraftAsALearner() throws Exception {
    // Given
    val course = courses.draft();
    val owner = ownerOf(course);

    // When
    val response = http.request(port, "GET", LEARN_COURSES + course.code().value(), owner, null);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void aRealLearnerGetsNotFoundOnADraftAndTheCourseWhenActive() throws Exception {
    // Given
    val draft = courses.draft();
    val active = courses.active();
    val learner = courses.reader();

    // When
    val onDraft = http.request(port, "GET", LEARN_COURSES + draft.code().value(), learner, null);
    val onActive = http.request(port, "GET", LEARN_COURSES + active.code().value(), learner, null);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), onDraft.statusCode(), onDraft.body());
    assertEquals(HttpStatus.OK.value(), onActive.statusCode(), onActive.body());
  }

  @Test
  void aLensOnAnotherCourseGetsNotFound() throws Exception {
    // Given
    val previewed = courses.draft();
    val other = courses.draft();
    val owner = ownerOf(previewed, other);
    val preview = startPreview(owner, previewed, PreviewContentVersion.DRAFT);

    // When
    val response = get(owner, other, preview);

    // Then
    assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode(), response.body());
  }

  @Test
  void theResponseHoldsLearnerFieldsOnly() throws Exception {
    // Given
    val course = courses.active();

    // When
    val response =
        http.request(port, "GET", LEARN_COURSES + course.code().value(), courses.reader(), null);

    // Then
    val fields = new TreeSet<String>();
    json(response).propertyNames().forEach(fields::add);
    assertEquals(new TreeSet<>(LEARNER_FIELDS), fields);
  }

  private HttpResponse<String> get(final String bearer, final Course course, final long preview)
      throws Exception {
    return http.request(
        port,
        "GET",
        LEARN_COURSES + course.code().value(),
        bearer,
        null,
        Map.of(HttpHeaderNames.PREVIEW_SESSION, Long.toString(preview)));
  }

  private long startPreview(
      final String bearer, final Course course, final PreviewContentVersion version)
      throws Exception {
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
                course.id().toString(),
                "contentVersion",
                version.name()));
    assertEquals(HttpStatus.CREATED.value(), response.statusCode(), response.body());
    return Long.parseLong(json(response).path("id").asString());
  }

  /** The bearer of a user whose only course permissions are the persisted course-owner grants. */
  private String ownerOf(final Course... owned) {
    val subject = UUID.randomUUID().toString();
    val userId = identities.externalUser(subject);
    for (val course : owned) {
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
    return jwt(subject, null);
  }

  private JsonNode json(final HttpResponse<String> response) {
    return http.assertJsonBody(response, response.statusCode());
  }
}
