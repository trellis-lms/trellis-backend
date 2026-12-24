package io.trellis.assessment.api.dto;

/** What the gradebook can be narrowed to: how a paper was handed in, or where its marking is. */
public enum GradebookStatus {
  /** Handed in, on time or late. */
  HANDED_IN,
  LATE,
  NOT_HANDED_IN,
  TO_MARK,
  READY,
  RELEASED,
  CHANGED
}
