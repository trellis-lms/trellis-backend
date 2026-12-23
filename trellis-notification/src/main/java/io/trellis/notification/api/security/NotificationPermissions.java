package io.trellis.notification.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.notification.NotificationModule;

/**
 * Permissions of the Notification module. Roles are seeded through {@code role_permission}, seeded
 * by {@code db/changelog/schema/notification/003-notification-roles.sql} and {@code
 * 005-inbox-permission.sql}. "Staff" is not a role check in code: whoever holds {@link #READ_STAFF}
 * sees STAFF notifications.
 */
@PermissionCatalog(module = NotificationModule.NAME)
public final class NotificationPermissions {
  /** Read published notifications addressed to everyone. */
  public static final String READ = "notification:read";

  /**
   * Also read published notifications addressed to staff. Without it a STAFF notification answers
   * 404, not 403.
   */
  public static final String READ_STAFF = "notification:read-staff";

  /** Create, edit, publish and archive notifications; see drafts and archived notifications. */
  public static final String MANAGE = "notification:manage";

  /** Read and mark the caller's own inbox. No request names a user, so it reaches nobody else's. */
  public static final String INBOX_USE = "notification-inbox:use";

  private NotificationPermissions() {}
}
