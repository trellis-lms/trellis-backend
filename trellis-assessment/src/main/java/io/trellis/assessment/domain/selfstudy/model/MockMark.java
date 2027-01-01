package io.trellis.assessment.domain.selfstudy.model;

/** How one question went. */
public enum MockMark {
  CORRECT,
  PARTIAL,
  WRONG,
  /** An essay, or a question without a key: the learner compares it themself. */
  SELF_CHECK
}
