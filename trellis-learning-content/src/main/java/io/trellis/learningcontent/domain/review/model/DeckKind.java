package io.trellis.learningcontent.domain.review.model;

/**
 * Where a card's deck comes from: the learner's own words, or the sentence cards of one video.
 * Lesson decks come with teacher video lessons.
 */
public enum DeckKind {
  OWN,
  VIDEO
}
