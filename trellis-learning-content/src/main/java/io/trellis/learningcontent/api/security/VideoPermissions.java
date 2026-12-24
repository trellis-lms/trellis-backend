package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of the video feature. {@link #RECORD} is held by the {@code transcript-worker} role;
 * {@link #STUDY} is held by {@code learner} and {@code platform-admin}. Both are seeded by {@code
 * db/changelog/schema/learning-content/005-learning-content-roles.sql}.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class VideoPermissions {
  /** Record the result of a transcript, translation or readings request (the worker's writes). */
  public static final String RECORD = "video-transcript:record";

  /** Use the signed-in learner endpoints of the video study feature. */
  public static final String STUDY = "video-study:use";

  private VideoPermissions() {}
}
