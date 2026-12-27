package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.TeachingAccess;
import io.trellis.learningcontent.api.security.CoursePermissions;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Someone who may create a course teaches; the web app draws the same line. */
@Component
@RequiredArgsConstructor
public class CourseTeachingAccess implements TeachingAccess {
  private final AuthorizationService authorizationService;

  @Override
  public boolean isTeacher(final RequestContext ctx) {
    return authorizationService
        .decide(ctx, PermissionRequirement.allOf(CoursePermissions.CREATE), ResourceScope.global())
        .allowed();
  }
}
