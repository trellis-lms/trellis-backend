package io.trellis.assessment.api.security;

/** Names of the rate-limit policies of the Assessment module. */
public final class AssessmentRateLimitPolicies {
  /** Every write of a bank, question or exam, per signed-in actor. */
  public static final String WRITE = "assessment.write";

  private AssessmentRateLimitPolicies() {}
}
