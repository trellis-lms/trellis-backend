package io.trellis.learningcontent.domain.review.model;

/**
 * Where a card's deck comes from: the learner's own words, the sentence cards of one video, or the
 * words saved from one teacher video lesson.
 */
public enum DeckKind {
  OWN,
  VIDEO,
  LESSON
}
