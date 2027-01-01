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
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserAdminActionType;
import io.trellis.identity.domain.user.UserStatus;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lifts a suspension. The account returns to {@code ACTIVE} when its email was verified and to
 * {@code PENDING_VERIFICATION} otherwise; it starts with no session.
 */
@Service
@RequiredArgsConstructor
public class RestoreUserUseCase {
  private final UserRepository userRepository;
  private final UserAdminActionRepository actions;
  private final UserAdminQueries queries;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_MANAGE)
  @Idempotent(key = "#userId + ':' + #idempotencyKey")
  @Transactional
  @Audited(
      action = IdentityAuditActions.USER_RESTORED,
      aggregateType = IdentityAuditActions.USER_AGGREGATE_TYPE,
      aggregateId = "#userId")
  @Observed(name = "identity.user-admin.restore")
  public AdminUserDetail execute(
      final RequestContext ctx,
      final long userId,
      final String reason,
      final String idempotencyKey) {
    final Instant now = ctx.requestTime();
    final User user =
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    // Deleting is final: an anonymised row is disabled, but it is nobody's account any more.
    if (user.isDeleted()) {
      throw IdentityErrors.accountDeleted();
    }
    if (user.status() != UserStatus.DISABLED) {
      throw IdentityErrors.userNotDisabled();
    }

    userRepository.changeStatus(userId, user.statusAfterRestore(), now);
    actions.record(
        UserAdminMapper.toUserAdminAction(
            ctx.actor(), userId, UserAdminActionType.RESTORED, null, reason, now));

    return queries
        .detail(userId, now)
        .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
  }
}
