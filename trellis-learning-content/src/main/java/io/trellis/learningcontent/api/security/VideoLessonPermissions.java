package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of video lessons, held by {@code instructor} and seeded by {@code
 * db/changelog/schema/learning-content/018-video-lesson.sql}. The owner check in the application
 * keeps each teacher to their own.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class VideoLessonPermissions {
  public static final String READ = "video-lesson:read";

  public static final String MANAGE = "video-lesson:manage";

  private VideoLessonPermissions() {}
}
