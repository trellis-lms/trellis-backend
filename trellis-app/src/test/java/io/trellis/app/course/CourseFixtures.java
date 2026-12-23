package io.trellis.app.course;

import static io.trellis.app.support.TestJwtIssuer.jwt;

import io.trellis.app.support.IdentityFixtures;
import io.trellis.app.support.TestApiClient;
import io.trellis.common.id.ReferenceCodeGenerator;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.learningcontent.application.course.port.CourseRepository;
import io.trellis.learningcontent.domain.course.model.Course;
import io.trellis.learningcontent.domain.course.model.CourseDetails;
import io.trellis.learningcontent.domain.course.value.CourseCode;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.val;

@RequiredArgsConstructor
public class CourseFixtures {
  private static final String ADMINISTRATOR_ROLE = "platform-admin";
  private static final String READER_ROLE = "learner";
  private static final String INSTRUCTOR_ROLE = "instructor";
  private static final String RESOURCE_TYPE = "course";
  private static final String GRANTED_BY = "course-test-fixture";

  private final CourseRepository courses;
  private final RoleGrantStore grants;
  private final IdentityFixtures identities;
  private final TestApiClient api;
  private final Clock clock;
  private final ReferenceCodeGenerator codes = new ReferenceCodeGenerator(CourseCode.PREFIX);

  Course draft() {
    return persist(false);
  }

  Course active() {
    return persist(true);
  }

  CourseDetails details() {
    return new CourseDetails("Course fixture", "Course authorization fixture");
  }

  CourseDetails editedDetails() {
    return new CourseDetails("Edited course", "Updated by a scoped manager");
  }

  String administrator() {
    return jwt(UUID.randomUUID().toString(), ADMINISTRATOR_ROLE);
  }

  /** Sign-up gives learner only, so a native teacher holds instructor as a stored grant. */
  String nativeInstructor(final int port) throws Exception {
    val userId = identities.nativeUser(UserStatus.ACTIVE);
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    userId,
                    GrantSubjectType.USER,
                    INSTRUCTOR_ROLE,
                    ResourceScope.global(),
                    clock.instant(),
                    GRANTED_BY,
                    null));
    return api.login(port, userId);
  }

  String reader() {
    return jwt(UUID.randomUUID().toString(), READER_ROLE);
  }

  String readerOf(final Course course) {
    val subject = UUID.randomUUID().toString();
    grant(identities.externalUser(subject), READER_ROLE, course);
    // No role claim: READ comes exclusively from the persisted course-scoped grant.
    return jwt(subject, null);
  }

  String nativeManagerOf(final Course course, final int port) throws Exception {
    val user = identities.nativeUser(UserStatus.ACTIVE);
    grant(user, ADMINISTRATOR_ROLE, course);
    return api.login(port, user);
  }

  private Course persist(final boolean active) {
    val now = clock.instant();
    return identities
        .tx()
        .execute(
            status -> {
              val draft =
                  courses.create(Course.draft(CourseCode.generate(codes), details(), null, now));
              if (!active) {
                return draft;
              }
              val activated = draft.activate(now);
              courses.update(activated);
              return activated;
            });
  }

  private void grant(final Long subject, final String role, final Course course) {
    identities
        .tx()
        .executeWithoutResult(
            status ->
                grants.grant(
                    subject,
                    GrantSubjectType.USER,
                    role,
                    ResourceScope.of(RESOURCE_TYPE, course.id().toString()),
                    clock.instant(),
                    GRANTED_BY,
                    null));
  }
}
