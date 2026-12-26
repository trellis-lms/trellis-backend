package io.trellis.assessment.application.questionset.support;

import io.trellis.assessment.api.security.AssessmentPermissions;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.AuthorizationService;
import io.trellis.common.security.PermissionRequirement;
import io.trellis.common.security.ResourceScope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Whether the caller may use a share at all, decided when they read and not only when the exam was
 * shared: someone who stops being a teacher reads nothing through the shares they were given.
 */
@Service
@RequiredArgsConstructor
public class ShareReading {
  private static final PermissionRequirement VIEW =
      PermissionRequirement.anyOf(AssessmentPermissions.QUESTION_SET_VIEW);

  private final AuthorizationService authorization;

  public boolean allowed(final RequestContext ctx) {
    return authorization.decide(ctx, VIEW, ResourceScope.global()).allowed();
  }
}
