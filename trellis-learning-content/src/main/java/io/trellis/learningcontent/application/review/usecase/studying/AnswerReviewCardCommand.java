package io.trellis.learningcontent.application.review.usecase.studying;

import io.trellis.learningcontent.domain.review.model.Rating;

/**
 * One answer to a card.
 *
 * @param clientReviewId made by the client once per answer, so a retry is stored once
 * @param expectedVersion the card version the learner saw; another device's answer moves it
 * @param durationMs how long the card was shown; longer than five minutes counts as five
 */
public record AnswerReviewCardCommand(
    String clientReviewId,
    String cardId,
    Rating rating,
    Long expectedVersion,
    Integer durationMs) {}
