package io.trellis.learningcontent.domain.answer.model;

/** How a word typed for a review card went. */
public enum TypedAnswerResult {
  RIGHT,
  /** Right but for accents or marks. */
  NEAR,
  WRONG
}
