package io.trellis.learningcontent.application.review.view;

import io.trellis.learningcontent.domain.review.model.Rating;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A stored answer and the card after it, with fresh previews. A retry answers the same. */
public record ReviewAnswerView(@NotNull ReviewCardView card, @NotNull AnswerView answer) {

  /** What the answer did. */
  public record AnswerView(
      @NotNull String clientReviewId,
      @NotNull Rating rating,
      @NotNull Instant reviewedAt,
      @NotNull Instant dueAfter,
      @NotNull int scheduledDays) {}
}
