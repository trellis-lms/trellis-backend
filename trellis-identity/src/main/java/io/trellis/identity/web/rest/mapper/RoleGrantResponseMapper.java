package io.trellis.identity.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.port.RoleGrant;
import io.trellis.identity.web.rest.dto.authorization.RoleGrantPage;
import io.trellis.identity.web.rest.dto.authorization.RoleGrantView;

/** Maps role grants to their REST response records. */
public final class RoleGrantResponseMapper {
  private RoleGrantResponseMapper() {}

  public static RoleGrantView toRoleGrantView(final RoleGrant grant) {
    return new RoleGrantView(
        grant.id(),
        grant.subjectType(),
        grant.userId().toString(),
        grant.role(),
        grant.scope().type(),
        grant.scope().id(),
        grant.grantedAt(),
        grant.grantedBy(),
        grant.expiresAt());
  }

  public static RoleGrantPage toRoleGrantPage(final CursorPage<RoleGrant> page) {
    final CursorPage<RoleGrantView> views = page.map(RoleGrantResponseMapper::toRoleGrantView);
    return new RoleGrantPage(views.items(), views.nextCursor(), views.hasNext());
  }
}
