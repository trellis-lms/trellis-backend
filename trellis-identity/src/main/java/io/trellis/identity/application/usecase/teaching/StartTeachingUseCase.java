package io.trellis.identity.application.usecase.teaching;

import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityRoles;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.AccountAudit;
import io.trellis.identity.application.support.SelfCallers;
import io.trellis.identity.application.support.TeachingEligibility;
import io.trellis.identity.application.view.MyTeachingView;
import io.trellis.identity.application.view.TeachingStatus;
import io.trellis.platform.security.authz.GrantSubjectType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives the caller the {@code instructor} role for their own account. The user and the role are
 * never taken from the request. Repeating it changes nothing.
 */
@Service
@RequiredArgsConstructor
public class StartTeachingUseCase {
  private final TeachingEligibility eligibility;
  private final RoleGrantStore roleGrants;
  private final AccountAudit accountAudit;

  @SecurityAudited(value = SecurityAction.ROLE_GRANT, recordSuccess = true)
  @Transactional
  public MyTeachingView execute(final RequestContext ctx) {
    switch (eligibility.of(ctx)) {
      case TEACHING -> {
        return new MyTeachingView(TeachingStatus.TEACHING);
      }
      case SWITCHED_OFF -> throw IdentityErrors.teachingStartDisabled();
      case REMOVED -> throw IdentityErrors.teachingRemoved();
      case AVAILABLE -> {}
    }
    final Long userId = SelfCallers.userIdOf(ctx);

    roleGrants.grant(
        userId,
        GrantSubjectType.USER,
        IdentityRoles.INSTRUCTOR,
        ResourceScope.global(),
        ctx.requestTime(),
        ctx.actor().id(),
        null);
    accountAudit.teachingStarted(ctx, userId);

    return new MyTeachingView(TeachingStatus.TEACHING);
  }
}
