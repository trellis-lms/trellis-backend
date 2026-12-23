package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.classroom.api.security.ClassroomScopes;
import io.trellis.classroom.application.teachingclass.port.TeachingClassRepository;
import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.GrantResourceLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Registers the {@code class} scope type (ADR 0020): a grant may only name a real class. */
@Component
@RequiredArgsConstructor
public class ClassGrantResourceLookup implements GrantResourceLookup {
  private final TeachingClassRepository classRepository;

  @Override
  public String scopeType() {
    return ClassroomScopes.CLASS;
  }

  @Override
  public boolean exists(final String resourceId) {
    final Long classId;
    try {
      classId = EntityIds.parse(resourceId);
    } catch (IllegalArgumentException malformed) {
      return false;
    }
    return classRepository.existsById(classId);
  }
}
