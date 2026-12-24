package io.trellis.learningcontent.domain.review.model;

/** The FSRS state of a card. Suspension is not a state: it sits beside the schedule. */
public enum CardState {
  NEW,
  LEARNING,
  REVIEW,
  RELEARNING
}
