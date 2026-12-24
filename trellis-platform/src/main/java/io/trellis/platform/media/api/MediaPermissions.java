package io.trellis.platform.media.api;

import io.trellis.common.security.PermissionCatalog;

/** Permissions of stored pictures. Who may read one picture is still decided per picture. */
@PermissionCatalog(module = MediaPermissions.MODULE)
public final class MediaPermissions {
  static final String MODULE = "media";

  /** Ask for an upload and confirm it. */
  public static final String UPLOAD = "media:upload";

  /** Ask for a short-lived link to a picture the caller may see. */
  public static final String READ = "media:read";

  private MediaPermissions() {}
}
