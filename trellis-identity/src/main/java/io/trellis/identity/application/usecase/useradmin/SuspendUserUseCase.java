package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.mapper.UserAdminMapper;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.UserAdminActionRepository;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserAdminActionType;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Suspends an account: it can no longer sign in, and every live session and preview ends in the
 * same transaction. The last active account that can manage users, and one's own account, cannot be
 * suspended.
 */
@Service
@RequiredArgsConstructor
public class SuspendUserUseCase {
  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final PreviewSessionRepository previewSessionRepository;
  private final PermissionHolders permissionHolders;
  private final UserAdminActionRepository actions;
  private final BreakGlassAccounts breakGlassAccounts;
  private final UserAdminQueries queries;

  // The key is scoped to the account, so one key reused for another account is a new request.
  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_MANAGE)
  @Idempotent(key = "#userId + ':' + #idempotencyKey")
  @Transactional
  @Audited(
      action = IdentityAuditActions.USER_SUSPENDED,
      aggregateType = IdentityAuditActions.USER_AGGREGATE_TYPE,
      aggregateId = "#userId")
  @Observed(name = "identity.user-admin.suspend")
  public AdminUserDetail execute(
      final RequestContext ctx,
      final long userId,
      final String reason,
      final String idempotencyKey) {
    if (ActorIds.userIdOf(ctx.actor()).filter(caller -> caller == userId).isPresent()) {
      throw IdentityErrors.selfSuspend();
    }
    final Instant now = ctx.requestTime();

    // Lock order: the roles that carry user:manage, then the user, then the sessions. Sign-in
    // takes the user before the sessions, so the order never inverts.
    permissionHolders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
    final User user =
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    if (breakGlassAccounts.protects(user)) {
      throw IdentityErrors.accountProtected();
    }
    if (user.status() == UserStatus.DISABLED) {
      throw IdentityErrors.userAlreadyDisabled();
    }
    if (permissionHolders.isOnlyActiveHolder(userId, IdentityPermissions.USER_MANAGE, now)) {
      throw IdentityErrors.lastAdminAccount();
    }

    userRepository.changeStatus(userId, UserStatus.DISABLED, now);
    // A sign-in that read the account as active just before this commit can still open a session;
    // every native request re-checks the account status, so that session authenticates nothing.
    userSessionRepository.endSessionsOfUser(userId, SessionEndReason.ACCOUNT_DISABLED, now);
    previewSessionRepository.endActiveForUser(userId, now);
    actions.record(
        UserAdminMapper.toUserAdminAction(
            ctx.actor(), userId, UserAdminActionType.SUSPENDED, null, reason, now));

    return queries
        .detail(userId, now)
        .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
  }
}
