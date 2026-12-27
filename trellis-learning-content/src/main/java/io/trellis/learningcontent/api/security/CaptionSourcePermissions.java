package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of the caption sources, seeded by {@code
 * db/changelog/schema/learning-content/009-caption-source-permissions.sql}. No role holds both
 * {@link #MANAGE_KEYS} and {@link #READ_KEYS}: a person can replace a key but never read it.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class CaptionSourcePermissions {
  /** Order the sources, turn them on and off, cap them and see what they used. */
  public static final String MANAGE = "caption-source:manage";

  /** Save or remove a paying account's key. */
  public static final String MANAGE_KEYS = "caption-source-key:manage";

  /** Read the keys back; the workers only. */
  public static final String READ_KEYS = "caption-source-key:read";

  private CaptionSourcePermissions() {}
}
