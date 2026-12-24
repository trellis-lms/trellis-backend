package io.trellis.learningcontent.application.review.usecase.managing;

/** The learner's own text of a card; the schedule is kept. */
public record UpdateReviewCardCommand(String meaning, String note) {}
