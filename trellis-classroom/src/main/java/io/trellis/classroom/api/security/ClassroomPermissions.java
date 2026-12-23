package io.trellis.classroom.api.security;

import io.trellis.classroom.ClassroomModule;
import io.trellis.common.security.PermissionCatalog;

/**
 * Permissions of the Classroom module, seeded by {@code
 * schema/classroom/002-classroom-permissions.sql}. Holding read or manage is not enough to reach a
 * class: only its owner may.
 */
@PermissionCatalog(module = ClassroomModule.NAME)
public final class ClassroomPermissions {
  /** Read the classes the caller teaches, their rosters and invite codes. */
  public static final String CLASS_READ = "class:read";

  /**
   * Create, edit, archive and restore the caller's classes; make and revoke codes; remove students.
   */
  public static final String CLASS_MANAGE = "class:manage";

  /** Join a class with an invite code and read the classes the caller belongs to. */
  public static final String CLASS_JOIN = "class:join";

  private ClassroomPermissions() {}
}
