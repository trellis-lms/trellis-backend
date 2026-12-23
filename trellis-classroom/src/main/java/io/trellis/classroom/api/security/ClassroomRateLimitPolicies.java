package io.trellis.classroom.api.security;

/** Names of the rate-limit policies of the Classroom module. */
public final class ClassroomRateLimitPolicies {
  /** Every teacher write: classes, invite codes and removals, per signed-in actor. */
  public static final String WRITE = "classroom.write";

  /** Joining with a code, per signed-in actor: it bounds guessing codes. */
  public static final String INVITE_ACCEPT = "classroom.invite-accept";

  private ClassroomRateLimitPolicies() {}
}
