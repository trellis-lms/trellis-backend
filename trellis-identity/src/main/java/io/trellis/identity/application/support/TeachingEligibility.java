package io.trellis.identity.application.support;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.identity.api.security.IdentityRoles;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.TeachingAccess;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.view.TeachingStatus;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Decides, for the caller's own account only, whether teaching can be started. */
@Component
@RequiredArgsConstructor
public class TeachingEligibility {
  private final UserRepository users;
  private final TeachingAccess teaching;
  private final RoleGrantStore roleGrants;
  private final AuthMethodSettingsRepository settings;

  /**
   * @throws ForbiddenException for anything but an active person account
   */
  public TeachingStatus of(final RequestContext ctx) {
    final Long userId = SelfCallers.userIdOf(ctx);
    final User user = users.userById(userId).orElseThrow(ForbiddenException::new);
    if (user.type() != UserType.USER || user.status() != UserStatus.ACTIVE) {
      throw new ForbiddenException();
    }
    if (teaching.isTeacher(ctx)) {
      return TeachingStatus.TEACHING;
    }
    if (roleGrants.wasRemoved(userId, IdentityRoles.INSTRUCTOR, ctx.requestTime())) {
      return TeachingStatus.REMOVED;
    }

    return settings.load().selfTeachingEnabled()
        ? TeachingStatus.AVAILABLE
        : TeachingStatus.SWITCHED_OFF;
  }
}
