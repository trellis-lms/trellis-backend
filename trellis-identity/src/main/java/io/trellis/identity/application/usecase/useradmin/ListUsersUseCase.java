package io.trellis.identity.application.usecase.useradmin;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.security.IdentityPermissions;
import io.trellis.identity.application.port.UserAdminQueries;
import io.trellis.identity.application.port.UserDirectoryFilter;
import io.trellis.identity.application.support.UserDirectoryFilters;
import io.trellis.identity.application.view.AdminUserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of accounts, newest first, for an administrator searching the directory. */
@Service
@RequiredArgsConstructor
public class ListUsersUseCase {
  private final UserAdminQueries queries;
  private final UserDirectoryFilters directoryFilters;

  @SecurityAudited(value = SecurityAction.USER_ADMIN, recordSuccess = false)
  @RequiresPermission(anyOf = IdentityPermissions.USER_READ)
  @Transactional(readOnly = true)
  @Observed(name = "identity.user-admin.list")
  public CursorPage<AdminUserSummary> execute(
      final RequestContext ctx, final ListUsersQuery query, final String after, final int first) {
    PageSize.require(first);

    final UserDirectoryFilter filter = directoryFilters.of(query);

    return queries.page(filter, ctx.requestTime(), after, first);
  }
}
