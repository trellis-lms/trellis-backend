package io.trellis.identity.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.identity.IdentityModule;

/**
 * Permissions of the identity module. Granted to {@code platform-admin} by {@code
 * db/changelog/schema/identity/009-identity-roles.sql}, {@code 014-user-admin-roles.sql} and {@code
 * 024-feedback-permission.sql}, {@code 028-mail-setting-permission.sql} and {@code
 * 031-user-delete-and-email-change.sql}.
 */
@PermissionCatalog(module = IdentityModule.NAME)
public final class IdentityPermissions {
  /** Read sign-in method settings and their revision history. */
  public static final String SETTINGS_READ = "settings:read";

  /** Change enabled sign-in methods. */
  public static final String SETTINGS_WRITE = "settings:write";

  /** List and inspect accounts and their sessions. */
  public static final String USER_READ = "user:read";

  /** Suspend and restore accounts and end their sessions. */
  public static final String USER_MANAGE = "user:manage";

  /** Delete an account, which erases what it holds about the person. */
  public static final String USER_DELETE = "user:delete";

  /** Give another account a temporary password, which its owner must replace at sign-in. */
  public static final String USER_SET_PASSWORD = "user:set-password";

  /** Read what people sent as feedback, with who sent it, and mark its state. */
  public static final String FEEDBACK_MANAGE = "feedback:manage";

  /** Read and change the mail server account mail is sent through, and send a test mail. */
  public static final String MAIL_SETTINGS_MANAGE = "mail-settings:manage";

  private IdentityPermissions() {}
}
