package io.trellis.assessment.api.security;

/**
 * Resource scope types that grants of assessment roles will use (ADR 0015). They are registered in
 * the grant catalogue now so later stories can attach roles; no access rule uses them yet.
 */
public final class AssessmentScopes {
  /** One item set, by its numeric id. */
  public static final String ITEM_SET = "item-set";

  /**
   * A class of learners and teachers. The module that will own classes is not decided yet, so the
   * name lives here only until that module exists.
   */
  public static final String CLASS = "class";

  private AssessmentScopes() {}
}
