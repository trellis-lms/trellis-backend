package io.trellis.learningcontent.web.rest.dto.publiclibrary;

import io.trellis.learningcontent.application.video.usecase.publiclibrary.SetVideoVisibilityCommand;
import jakarta.validation.constraints.NotNull;

public record SetVideoVisibilityRequest(@NotNull Boolean hidden, String reason) {
  public SetVideoVisibilityCommand toCommand() {
    return new SetVideoVisibilityCommand(hidden, reason);
  }
}
