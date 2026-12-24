package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One answer as the calendar's day panel lists it.
 *
 * @param cardId null when the card was deleted since
 * @param word the card's text at the answer
 */
public record ReviewDayAnswerView(
    @NotNull String clientReviewId,
    String cardId,
    @NotNull CardType cardType,
    @NotNull String word,
    @NotNull Rating rating,
    @NotNull Instant reviewedAt,
    @NotNull int durationMs) {}
