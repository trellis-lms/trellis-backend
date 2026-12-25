package io.trellis.assessment.api.dto;

/** Where a question of a practice set stands for its author. */
public enum PracticeQuestionState {
  /** Known on its latest turn. */
  KNOWN,
  /** Missed on its latest turn. */
  MISSED,
  /** Never turned since it was written or last edited. */
  NEW
}
