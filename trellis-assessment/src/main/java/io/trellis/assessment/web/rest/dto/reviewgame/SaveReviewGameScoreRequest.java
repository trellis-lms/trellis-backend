package io.trellis.assessment.web.rest.dto.reviewgame;

import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameScoreCommand;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;

/** The points of one finished timed game. */
public record SaveReviewGameScoreRequest(
    @NotNull @JsonDeserialize(using = WholeNumberDeserializer.class) Integer score) {

  public SaveReviewGameScoreCommand toCommand() {
    return new SaveReviewGameScoreCommand(score);
  }
}
