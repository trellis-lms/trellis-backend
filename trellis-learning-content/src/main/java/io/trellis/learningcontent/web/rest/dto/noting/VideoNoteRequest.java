package io.trellis.learningcontent.web.rest.dto.noting;

import io.trellis.learningcontent.application.video.usecase.noting.VideoNoteCommand;
import jakarta.validation.constraints.NotNull;

/** Body of a note create or edit; the rules are the application's. */
public record VideoNoteRequest(@NotNull Long atMs, @NotNull String body) {

  public VideoNoteCommand toCommand() {
    return new VideoNoteCommand(atMs, body);
  }
}
