package io.trellis.app.platform.infrastructure.authorization;

import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.TeachingAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Someone who may open the teaching home teaches; the web app draws the same line. */
@Component
@RequiredArgsConstructor
public class PermissionTeachingAccess implements TeachingAccess {
  private static final String TEACHES = AssessmentPermissions.EXAM_ROUND_READ;

  private final AuthorizationService authorizationService;

  @Override
  public boolean isTeacher(final RequestContext ctx) {
    return authorizationService
        .decide(ctx, PermissionRequirement.allOf(TEACHES), ResourceScope.global())
        .allowed();
  }
}
