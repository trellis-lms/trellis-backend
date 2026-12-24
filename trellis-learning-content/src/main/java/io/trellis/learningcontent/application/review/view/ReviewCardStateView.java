package io.trellis.learningcontent.application.review.view;

/**
 * The FSRS state of a card as the screens show it; a suspended card keeps its FSRS state inside.
 */
public enum ReviewCardStateView {
  NEW,
  LEARNING,
  REVIEW,
  RELEARNING,
  SUSPENDED
}
