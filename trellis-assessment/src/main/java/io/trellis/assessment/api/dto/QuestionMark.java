package io.trellis.assessment.api.dto;

/** How one question of a result went, without saying what the right answer is. */
public enum QuestionMark {
  RIGHT,
  PARTLY,
  WRONG,
  /** A person still has to mark it. */
  WAITING
}
