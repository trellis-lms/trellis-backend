package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.GrantResourceLookup;
import io.trellis.learningcontent.api.security.CoursePermissions;
import io.trellis.learningcontent.api.security.CourseScopes;
import io.trellis.learningcontent.application.course.port.CourseRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The course authorization scope uses the aggregate Long, not its public reference code. */
@Component
@RequiredArgsConstructor
public class CourseGrantResourceLookup implements GrantResourceLookup {
  private final CourseRepository courseRepository;

  @Override
  public String scopeType() {
    return CourseScopes.COURSE;
  }

  @Override
  public Optional<String> previewPermission() {
    return Optional.of(CoursePermissions.PREVIEW);
  }

  @Override
  public boolean exists(final String resourceId) {
    final Long courseId;
    try {
      courseId = EntityIds.parse(resourceId);
    } catch (IllegalArgumentException malformed) {
      return false;
    }
    return courseRepository.existsById(courseId);
  }
}
