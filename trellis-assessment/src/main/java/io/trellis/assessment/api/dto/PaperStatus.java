package io.trellis.assessment.api.dto;

/** Where a handed-in paper stands for the teacher. */
public enum PaperStatus {
  /** Some question waits for the teacher. */
  TO_MARK,
  /** Fully marked, not released to the student. */
  READY,
  RELEASED,
  /** Released, and the current score is no longer the released one. */
  CHANGED
}
