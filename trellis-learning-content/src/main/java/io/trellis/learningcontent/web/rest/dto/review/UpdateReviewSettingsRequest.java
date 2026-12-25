package io.trellis.learningcontent.web.rest.dto.review;

import io.trellis.learningcontent.application.review.usecase.settings.UpdateReviewSettingsCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/review/settings}; the daily limits are fixed and not part of it. */
public record UpdateReviewSettingsRequest(
    @NotNull Boolean sentenceCardsAutomatic,
    @NotNull Integer sentenceCardsPerDay,
    Integer dailyGoalMinutes) {

  public UpdateReviewSettingsCommand toCommand() {
    return new UpdateReviewSettingsCommand(
        sentenceCardsAutomatic, sentenceCardsPerDay, dailyGoalMinutes);
  }
}
