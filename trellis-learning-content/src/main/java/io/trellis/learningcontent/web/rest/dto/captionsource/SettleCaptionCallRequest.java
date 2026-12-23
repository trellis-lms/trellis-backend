package io.trellis.learningcontent.web.rest.dto.captionsource;

import io.trellis.learningcontent.api.dto.CaptionCallOutcome;
import io.trellis.learningcontent.application.video.usecase.captionsource.SettleCaptionCallCommand;
import jakarta.validation.constraints.NotNull;

public record SettleCaptionCallRequest(
    @NotNull CaptionCallOutcome outcome, @NotNull Long costMicros, @NotNull Long durationMs) {

  public SettleCaptionCallCommand toCommand(final String key) {
    return new SettleCaptionCallCommand(key, outcome, costMicros, durationMs);
  }
}
