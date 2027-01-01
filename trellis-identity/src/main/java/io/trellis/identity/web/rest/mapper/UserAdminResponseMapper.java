package io.trellis.identity.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.identity.application.view.AccountDeletion;
import io.trellis.identity.application.view.AdminUserDetail;
import io.trellis.identity.application.view.AdminUserSession;
import io.trellis.identity.application.view.AdminUserSummary;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserDetailView;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserPage;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserSessionPage;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserSessionView;
import io.trellis.identity.web.rest.dto.useradmin.AdminUserView;
import io.trellis.identity.web.rest.dto.useradmin.DeletedUserView;
import io.trellis.identity.web.rest.dto.useradmin.RevokedSessionsView;

/** Maps the administrator's user views to their REST response records; ids go out as text. */
public final class UserAdminResponseMapper {
  private UserAdminResponseMapper() {}

  public static AdminUserView toAdminUserView(final AdminUserSummary user) {
    return new AdminUserView(
        user.id().toString(),
        user.type(),
        user.email(),
        user.displayName(),
        user.status(),
        user.emailVerifiedAt(),
        user.createdAt(),
        user.protection());
  }

  public static AdminUserPage toAdminUserPage(final CursorPage<AdminUserSummary> page) {
    final CursorPage<AdminUserView> views = page.map(UserAdminResponseMapper::toAdminUserView);
    return new AdminUserPage(views.items(), views.nextCursor(), views.hasNext());
  }

  public static AdminUserDetailView toAdminUserDetailView(final AdminUserDetail user) {
    return new AdminUserDetailView(
        user.id().toString(),
        user.type(),
        user.email(),
        user.displayName(),
        user.status(),
        user.emailVerifiedAt(),
        user.createdAt(),
        user.updatedAt(),
        user.lastSignInAt(),
        user.activeSessionCount(),
        user.globalRoles(),
        user.emergencyAccount(),
        user.protection(),
        user.emailManagedExternally());
  }

  public static AdminUserSessionView toAdminUserSessionView(final AdminUserSession session) {
    return new AdminUserSessionView(
        session.id().toString(),
        session.createdAt(),
        session.endedAt(),
        session.endReason(),
        session.active(),
        session.clientIp(),
        session.userAgent());
  }

  public static AdminUserSessionPage toAdminUserSessionPage(
      final CursorPage<AdminUserSession> page) {
    final CursorPage<AdminUserSessionView> views =
        page.map(UserAdminResponseMapper::toAdminUserSessionView);
    return new AdminUserSessionPage(views.items(), views.nextCursor(), views.hasNext());
  }

  public static DeletedUserView toDeletedUserView(final AccountDeletion deletion) {
    return new DeletedUserView(deletion);
  }

  public static RevokedSessionsView toRevokedSessionsView(final int revokedCount) {
    return new RevokedSessionsView(revokedCount);
  }
}
