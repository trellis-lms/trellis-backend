package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.managing.UpdateReviewCardCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/review/cards/{id}}: the learner's own text; the schedule is kept. */
public record UpdateReviewCardRequest(@NotNull String meaning, String note) {

  public UpdateReviewCardCommand toCommand() {
    return new UpdateReviewCardCommand(meaning, note);
  }
}
