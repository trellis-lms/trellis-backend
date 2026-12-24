package io.trellis.learningcontent.web.rest.dto.identifying;

import io.trellis.learningcontent.application.video.usecase.identifying.UpdateVideoLearnerSettingsCommand;
import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code PUT /api/video-study/me/settings}; validated in full by the application layer. The
 * daily card limits left this body when they became fixed: a client still sending them is not
 * refused, the fields are ignored.
 */
public record UpdateVideoLearnerSettingsRequest(@NotNull String timeZone) {

  public UpdateVideoLearnerSettingsCommand toCommand() {
    return new UpdateVideoLearnerSettingsCommand(timeZone);
  }
}
