package io.trellis.assessment.api.dto;

/** What there is to do with a line of a student's to-do list. */
public enum AssignmentGroup {
  /** Running, or not started yet and open. */
  TO_DO,
  /** Handed in already, and the student may take it again. */
  AGAIN,
  UPCOMING,
  /** Handed in or missed. */
  DONE
}
