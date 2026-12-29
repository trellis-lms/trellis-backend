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
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityAuditActions;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.mapper.UserAdminMapper;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.PreviewSessionRepository;
import io.trellis.identity.application.port.TokenCodec.SecretToken;
import io.trellis.identity.application.port.UserAdminActionRepository;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserMailSender;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.ActionTokens;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.domain.action.UserActionType;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserAdminActionType;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives an account a temporary password and signs it out everywhere. Its owner must replace that
 * password at the next sign-in. The address is not verified by this and a suspension stays. Not for
 * the caller's own account, a recovery account or an account without a native login.
 */
@Service
@RequiredArgsConstructor
public class SetUserPasswordUseCase {

  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final PreviewSessionRepository previewSessionRepository;
  private final UserAdminActionRepository actions;
  private final PermissionHolders permissionHolders;
  private final BreakGlassAccounts breakGlassAccounts;
  private final AuthMethodSettingsRepository authMethodSettings;
  private final PasswordHasher passwordHasher;
  private final ActionTokens actionTokens;
  private final UserMailSender userMailSender;
  private final IdentityProperties identityProperties;
  private final UserAdminQueries queries;

  // The key is scoped to the account, so one key reused for another account is a new request. What
  // is stored for a replay is the returned account, which holds nothing of the password.
  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_SET_PASSWORD)
  @Idempotent(key = "#userId + ':' + #idempotencyKey")
  @Transactional
  @Audited(
      action = IdentityAuditActions.USER_PASSWORD_SET,
      aggregateType = IdentityAuditActions.USER_AGGREGATE_TYPE,
      aggregateId = "#userId")
  @Observed(name = "identity.user-admin.set-password")
  public AdminUserDetail execute(
      final RequestContext ctx,
      final long userId,
      final String newPassword,
      final String reason,
      final String idempotencyKey) {
    if (ActorIds.userIdOf(ctx.actor()).filter(caller -> caller == userId).isPresent()) {
      throw IdentityErrors.selfPasswordSet();
    }
    if (!authMethodSettings.currentMethods().password()) {
      throw IdentityErrors.authMethodDisabled();
    }
    final Instant now = ctx.requestTime();

    // Same lock order as suspension.
    permissionHolders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
    final User user =
        userRepository
            .findAndLockUserById(userId)
            .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
    if (breakGlassAccounts.protects(user)) {
      throw IdentityErrors.accountProtected();
    }
    if (user.type() != UserType.USER || user.email() == null) {
      throw IdentityErrors.passwordNotSupported();
    }
    // Taking over the only account that can manage users is no smaller than suspending it.
    if (permissionHolders.isOnlyActiveHolder(userId, IdentityPermissions.USER_MANAGE, now)) {
      throw IdentityErrors.lastAdminPassword();
    }

    userRepository.setTemporaryPassword(userId, passwordHasher.hash(newPassword), now);
    userSessionRepository.endSessionsForPasswordReset(userId, now);
    previewSessionRepository.endActiveForUser(userId, now);
    userRepository.consumeActionTokens(userId, now);
    notifyOwner(ctx, user, now);
    actions.record(
        UserAdminMapper.toUserAdminAction(
            ctx.actor(), userId, UserAdminActionType.PASSWORD_SET, null, reason, now));

    return queries
        .detail(userId, now)
        .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
  }

  /** Queued in this transaction and sent later, so a mail server that is down changes nothing. */
  private void notifyOwner(final RequestContext ctx, final User user, final Instant now) {
    final SecretToken notice =
        actionTokens.issue(
            user,
            UserActionType.PASSWORD_SET_NOTICE,
            identityProperties.verifyEmailTokenTtl(),
            now);
    userMailSender.sendPasswordSetNotice(
        user.email(), user.displayName(), notice.raw(), ctx.locale());
  }
}
