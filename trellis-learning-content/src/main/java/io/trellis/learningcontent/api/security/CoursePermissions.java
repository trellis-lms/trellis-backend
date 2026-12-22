package io.trellis.learningcontent.api.security;

import io.trellis.common.security.PermissionCatalog;
import io.trellis.learningcontent.LearningContentModule;

/**
 * Permissions of the Course module. Roles are seeded through {@code role_permission}, seeded by
 * {@code db/changelog/schema/learning-content/005-learning-content-roles.sql}; a permission no
 * catalog declares fails setup, and a {@code @RequiresPermission} typo fails startup.
 */
@PermissionCatalog(module = LearningContentModule.NAME)
public final class CoursePermissions {
  /** Read the courses a caller is allowed to see. */
  public static final String READ = "course:read";

  /** Create a course owned by the caller. */
  public static final String CREATE = "course:create";

  /** Preview a course through a downscoped audience lens. */
  public static final String PREVIEW = "course:preview";

  /** Edit and archive courses; see drafts and archived courses. */
  public static final String MANAGE = "course:manage";

  private CoursePermissions() {}
}
