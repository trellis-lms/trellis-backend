package io.trellis.assessment.api.security;

/** Flag names of the Assessment module; declared in the app's {@code FeatureFlags}. */
public final class AssessmentFeatureFlags {
  private AssessmentFeatureFlags() {}

  /** Server switch for exams, rounds, attempts, practice sets, question banks and games. */
  public static final String EXAMS = "exams";

  /**
   * Server switch for the student's own study: saved items, flashcard review, notebook and streak.
   * Declared here because the mistake notebook lives in this module and learning-content depends on
   * it, not the other way round.
   */
  public static final String MY_LEARNING = "myLearning";

  /** Release flag for taking an exam through its link without an account. */
  public static final String GUEST_EXAM_LINKS = "guestExamLinks";
}
