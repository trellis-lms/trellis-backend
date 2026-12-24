package io.trellis.learningcontent.application.review.view;

/**
 * The card a save made or joined.
 *
 * @param created true when the save made the card (201), false when it existed (200)
 */
public record SavedReviewCardView(ReviewCardView card, boolean created) {}
