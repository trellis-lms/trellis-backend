package io.trellis.assessment.api.dto;

/** Where one student stands with one exam round, for work that waits for the exam. */
public enum RoundStandingState {
  /** The round asks nothing of the student: it was cancelled or is gone. */
  NONE,
  /** A paper was handed in. Barring the student afterwards does not take it back. */
  HANDED_IN,
  /**
   * The teacher voided the student's papers, whatever was handed in; or nothing was handed in and
   * nothing can be: barred, closed or archived.
   */
  MISSED,
  WAITING
}
