package io.trellis.identity.application.usecase.authorization;

import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.common.page.PageSize;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.application.port.RoleGrantFilter;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.GrantTargetValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One keyset page of grants, for an operator answering "who can do what here". */
@Service
@RequiredArgsConstructor
public class ListRoleGrantsUseCase {

  private final RoleGrantStore roleGrantStore;
  private final GrantTargetValidator grantTargetValidator;

  @SecurityAudited(value = SecurityAction.ROLE_GRANT_LIST, recordSuccess = true)
  @RequiresPermission(anyOf = PlatformPermissions.ROLE_GRANTS_MANAGE)
  @Transactional(readOnly = true)
  public CursorPage<RoleGrant> execute(
      final RequestContext ctx, final RoleGrantQuery query, final String after, final int first) {
    PageSize.require(first);
    // A malformed id is a client error (400), not a filter that silently matches nothing.
    final Long userId =
        query.subjectId() == null ? null : grantTargetValidator.parseSubjectId(query.subjectId());
    final RoleGrantFilter filter =
        new RoleGrantFilter(
            query.subjectType(), userId, query.role(), query.scopeType(), query.scopeId());

    return roleGrantStore.page(filter, after, first);
  }
}
