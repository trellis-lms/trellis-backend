package io.trellis.identity.application.usecase.authorization;

import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.PermissionHolders;
import io.trellis.identity.application.port.RoleGrantStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Takes a grant away. Revoking one that is already gone is a 404, not a silent success. */
@Service
@RequiredArgsConstructor
public class RevokeRoleGrantUseCase {
  static final String AUDIT_ACTION = "platform.role-grant.revoked";
  static final String AGGREGATE_TYPE = "RoleGrant";

  private final RoleGrantStore roleGrantStore;
  private final PermissionHolders permissionHolders;

  @SecurityAudited(value = SecurityAction.ROLE_REVOKE, recordSuccess = true)
  @RequiresPermission(anyOf = PlatformPermissions.ROLE_GRANTS_MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = AGGREGATE_TYPE, aggregateId = "#id")
  public void execute(final RequestContext ctx, final long id) {
    // Same rule and lock order as suspending an account: the holder lock first, then the change.
    if (permissionHolders.isHolderGrant(id, IdentityPermissions.USER_MANAGE)) {
      permissionHolders.lockHolderChanges(IdentityPermissions.USER_MANAGE);
      if (permissionHolders.isOnlyHolderGrant(
          id, IdentityPermissions.USER_MANAGE, ctx.requestTime())) {
        throw IdentityErrors.lastAdminAccount();
      }
    }
    roleGrantStore.recordRemoval(id, ctx.requestTime(), ctx.actor().id());
    if (!roleGrantStore.revoke(id)) {
      throw new TrellisException(
          IdentityErrorCode.ROLE_GRANT_NOT_FOUND,
          IdentityMessages.ROLE_GRANT_NOT_FOUND.formatted(id));
    }
  }
}
