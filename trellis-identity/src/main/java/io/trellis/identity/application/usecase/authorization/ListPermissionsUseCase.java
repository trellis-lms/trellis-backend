package io.trellis.identity.application.usecase.authorization;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.PlatformPermissions;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.application.port.PermissionQueries;
import io.trellis.identity.application.view.PermissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lists every permission that exists, including ones assigned to no role. This is the role
 * administrator's read: the permission table is the source of truth, checked against the code
 * catalogs at startup.
 */
@Service
@RequiredArgsConstructor
public class ListPermissionsUseCase {
  private final PermissionQueries queries;

  @SecurityAudited(value = SecurityAction.ROLE_GRANT_LIST, recordSuccess = false)
  @RequiresPermission(anyOf = PlatformPermissions.ROLE_GRANTS_MANAGE)
  @Transactional(readOnly = true)
  @Observed(name = "identity.permissions.list")
  public List<PermissionView> execute(final RequestContext ctx) {
    return queries.list();
  }
}
