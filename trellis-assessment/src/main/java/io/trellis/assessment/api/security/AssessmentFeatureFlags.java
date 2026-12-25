package io.trellis.assessment.api.security;

/** Flag names of the Assessment module; declared in the app's {@code FeatureFlags}. */
public final class AssessmentFeatureFlags {
  private AssessmentFeatureFlags() {}

  /** Release flag for taking an exam through its link without an account. */
  public static final String GUEST_EXAM_LINKS = "guestExamLinks";
}
