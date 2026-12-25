package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of the public video list. {@link #MODERATE} is held by {@code platform-admin}, {@link
 * #CLASSIFY} by the {@code video-sort-worker} role.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class PublicVideoPermissions {
  /** Hide a video from the public list, show it again, and read what is hidden. */
  public static final String MODERATE = "public-video:moderate";

  /** Record the groups a video was sorted into. */
  public static final String CLASSIFY = "public-video:classify";

  private PublicVideoPermissions() {}
}
