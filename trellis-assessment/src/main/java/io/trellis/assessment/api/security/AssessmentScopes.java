package io.trellis.assessment.api.security;

/**
 * Resource scope types that grants of assessment roles will use (ADR 0015). They are registered in
 * the grant catalogue now so later stories can attach roles; no access rule uses them yet.
 */
public final class AssessmentScopes {
  /** One question set, by its numeric id. */
  public static final String QUESTION_SET = "question-set";

  private AssessmentScopes() {}
}
