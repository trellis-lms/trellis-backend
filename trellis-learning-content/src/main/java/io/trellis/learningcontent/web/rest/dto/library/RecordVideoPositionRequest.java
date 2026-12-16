package io.trellis.learningcontent.web.rest.dto.library;

import io.trellis.learningcontent.application.video.usecase.library.RecordVideoPositionCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/video-study/me/videos/{videoId}/position}. */
public record RecordVideoPositionRequest(@NotNull Long positionMs) {

  public RecordVideoPositionCommand toCommand() {
    return new RecordVideoPositionCommand(positionMs);
  }
}
