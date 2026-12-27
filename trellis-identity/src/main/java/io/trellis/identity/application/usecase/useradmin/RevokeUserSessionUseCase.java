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
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.BreakGlassAccounts;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.user.UserAdminActionType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ends one session of an account. A session that is not this account's reads as 404; one that has
 * already ended is not an error, so an administrator can always repeat the request.
 */
@Service
@RequiredArgsConstructor
public class RevokeUserSessionUseCase {
  private final UserRepository userRepository;
  private final UserSessionRepository userSessionRepository;
  private final UserAdminActionRepository actions;
  private final BreakGlassAccounts breakGlassAccounts;
  private final UserAdminQueries queries;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_MANAGE)
  @Idempotent(key = "#userId + ':' + #sessionId + ':' + #idempotencyKey")
  @Transactional
  @Audited(
      action = IdentityAuditActions.SESSION_REVOKED,
      aggregateType = IdentityAuditActions.USER_SESSION_AGGREGATE_TYPE,
      aggregateId = "#sessionId")
  @Observed(name = "identity.user-admin.revoke-session")
  public void execute(
      final RequestContext ctx,
      final long userId,
      final long sessionId,
      final String reason,
      final String idempotencyKey) {
    if (!queries.sessionBelongsToUser(userId, sessionId)) {
      throw new NotFoundException(IdentityMessages.SESSION_NOT_FOUND);
    }
    if (userRepository.userById(userId).filter(breakGlassAccounts::protects).isPresent()) {
      throw IdentityErrors.accountProtected();
    }
    final Instant now = ctx.requestTime();

    if (userSessionRepository.endSessionOfUser(
        userId, sessionId, SessionEndReason.ADMIN_REVOKED, now)) {
      actions.record(
          UserAdminMapper.toUserAdminAction(
              ctx.actor(), userId, UserAdminActionType.SESSION_REVOKED, sessionId, reason, now));
    }
  }
}
