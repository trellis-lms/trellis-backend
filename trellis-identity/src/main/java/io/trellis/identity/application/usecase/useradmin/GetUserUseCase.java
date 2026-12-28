package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.view.AdminUserDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One account with its security summary. An unknown id is a 404. */
@Service
@RequiredArgsConstructor
public class GetUserUseCase {
  private final UserAdminQueries queries;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_READ)
  @Transactional(readOnly = true)
  @Observed(name = "identity.user-admin.get")
  public AdminUserDetail execute(final RequestContext ctx, final long userId) {
    return queries
        .detail(userId, ctx.requestTime())
        .orElseThrow(() -> new NotFoundException(IdentityMessages.USER_NOT_FOUND));
  }
}
