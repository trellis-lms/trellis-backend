package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.mapper.UserAdminMapper;
import io.trellis.identity.application.port.UserAdminActionRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.user.UserAdminActionType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ends every live session of an account without suspending it, and returns how many it ended. The
 * account may sign in again at once.
 */
@Service
@RequiredArgsConstructor
public class RevokeUserSessionsUseCase {
  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final UserAdminActionRepository actions;
  private final BreakGlassAccounts breakGlassAccounts;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_MANAGE)
  @Idempotent(key = "#userId + ':' + #idempotencyKey")
  @Transactional
  @Audited(
      action = IdentityAuditActions.SESSIONS_REVOKED,
      aggregateType = IdentityAuditActions.USER_AGGREGATE_TYPE,
      aggregateId = "#userId")
  @Observed(name = "identity.user-admin.revoke-sessions")
  public int execute(
      final RequestContext ctx,
      final long userId,
      final String reason,
      final String idempotencyKey) {
    final Instant now = ctx.requestTime();
    // The user row lock is taken first, as sign-in takes it, so a sign-in in flight finishes
    // before this ends the sessions and cannot leave a fresh one behind.
    if (breakGlassAccounts.protects(
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND)))) {
      throw IdentityErrors.accountProtected();
    }

    final int ended =
        userSessionRepository.endSessionsOfUser(userId, SessionEndReason.ADMIN_REVOKED, now);
    if (ended > 0) {
      actions.record(
          UserAdminMapper.toUserAdminAction(
              ctx.actor(), userId, UserAdminActionType.SESSIONS_REVOKED, null, reason, now));
    }
    return ended;
  }
}
