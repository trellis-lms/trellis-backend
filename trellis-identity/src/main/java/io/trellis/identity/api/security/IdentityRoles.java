package io.trellis.identity.api.security;

/** Names of the system roles identity itself relies on; seeded by the identity changesets. */
public final class IdentityRoles {
  /** The least-privileged entry role every native account holds; a learner preview shows this. */
  public static final String LEARNER = "learner";

  /** Lets a person own classes, exams and video lessons; they can give it to themselves. */
  public static final String INSTRUCTOR = "instructor";

  private IdentityRoles() {}
}
