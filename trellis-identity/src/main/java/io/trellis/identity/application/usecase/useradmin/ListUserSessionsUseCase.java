package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.page.CursorPage;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.view.AdminUserSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of an account's sessions, newest first. An unknown account is a 404. */
@Service
@RequiredArgsConstructor
public class ListUserSessionsUseCase {
  private final UserRepository userRepository;
  private final UserAdminQueries queries;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_READ)
  @Transactional(readOnly = true)
  @Observed(name = "identity.user-admin.sessions")
  public CursorPage<AdminUserSession> execute(
      final RequestContext ctx, final long userId, final String after, final int first) {
    PageSize.require(first);
    if (userRepository.userById(userId).isEmpty()) {
      throw new NotFoundException(IdentityMessages.USER_NOT_FOUND);
    }

    return queries.sessions(userId, after, first, ctx.requestTime());
  }
}
