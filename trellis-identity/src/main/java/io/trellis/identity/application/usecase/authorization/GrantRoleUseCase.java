package io.trellis.identity.application.usecase.authorization;

import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.ResourceScope;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.GrantTargetValidator;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives a subject a role over one scope. Repeating it with the same key returns the first result.
 */
@Service
@RequiredArgsConstructor
public class GrantRoleUseCase {
  static final String AUDIT_ACTION = "platform.role-grant.granted";
  static final String AGGREGATE_TYPE = "RoleGrant";

  private final RoleGrantStore roleGrantStore;
  private final GrantTargetValidator grantTargetValidator;

  @SecurityAudited(value = SecurityAction.ROLE_GRANT, recordSuccess = true)
  @RequiresPermission(anyOf = PlatformPermissions.ROLE_GRANTS_MANAGE)
  @Idempotent(key = "#idempotencyKey")
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = AGGREGATE_TYPE, aggregateId = "#result.id()")
  public RoleGrant execute(
      final RequestContext ctx,
      final GrantSubjectType subjectType,
      final String subjectId,
      final String role,
      final ResourceScope scope,
      final Instant expiresAt,
      final String idempotencyKey) {
    if (expiresAt != null && !expiresAt.isAfter(ctx.requestTime())) {
      throw new TrellisException(
          IdentityErrorCode.INVALID_EXPIRY, IdentityMessages.EXPIRES_AT_NOT_IN_FUTURE);
    }
    final Long userId = grantTargetValidator.parseSubjectId(subjectId);
    final GrantSubjectType holderType =
        grantTargetValidator.requireValid(subjectType, userId, scope);
    grantTargetValidator.requireRoleAllowed(role, holderType);

    return roleGrantStore.grant(
        userId, holderType, role, scope, ctx.requestTime(), ctx.actor().id(), expiresAt);
  }
}
