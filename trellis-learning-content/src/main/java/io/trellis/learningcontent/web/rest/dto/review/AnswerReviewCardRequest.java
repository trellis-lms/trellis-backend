package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.studying.AnswerReviewCardCommand;
import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code POST /api/review/answers}. The card's next schedule is never sent: the server
 * computes it, and an unknown field (an old client's schedule) is ignored.
 */
public record AnswerReviewCardRequest(
    @NotNull String clientReviewId,
    @NotNull String cardId,
    @NotNull Rating rating,
    @NotNull Long expectedVersion,
    Integer durationMs) {

  public AnswerReviewCardCommand toCommand() {
    return new AnswerReviewCardCommand(clientReviewId, cardId, rating, expectedVersion, durationMs);
  }
}
