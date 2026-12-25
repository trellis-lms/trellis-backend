package io.trellis.learningcontent.application.video.usecase.publiclibrary;

/** An admin's choice to hide a video from the public list, or to show it again. */
public record SetVideoVisibilityCommand(boolean hidden, String reason) {
  public SetVideoVisibilityCommand {
    reason = reason == null || reason.isBlank() ? null : reason.strip();
  }
}
