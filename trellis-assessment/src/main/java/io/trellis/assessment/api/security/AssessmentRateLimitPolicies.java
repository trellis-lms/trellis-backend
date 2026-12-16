package io.trellis.assessment.api.security;

/** Names of the rate-limit policies of the Assessment module. */
public final class AssessmentRateLimitPolicies {
  /** Every write of an item set or of its items, per signed-in actor. */
  public static final String WRITE = "assessment.write";

  private AssessmentRateLimitPolicies() {}
}
