package io.trellis.classroom.api.security;

/** Flag names of the Classroom module; declared in the app's {@code FeatureFlags}. */
public final class ClassroomFeatureFlags {
  private ClassroomFeatureFlags() {}

  /** Server switch for classes, rosters, invite codes and class posts. */
  public static final String CLASSES = "classes";
}
