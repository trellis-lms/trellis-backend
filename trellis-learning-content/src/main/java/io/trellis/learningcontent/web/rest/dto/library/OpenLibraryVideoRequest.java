package io.trellis.learningcontent.web.rest.dto.library;

import io.trellis.learningcontent.application.video.usecase.library.OpenLibraryVideoCommand;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/video-study/me/videos/{videoId}}; the rules are the application's. */
public record OpenLibraryVideoRequest(
    @NotNull String title,
    String channelName,
    Integer durationSeconds,
    String language,
    String transcriptId) {

  public OpenLibraryVideoCommand toCommand(final String videoId) {
    return new OpenLibraryVideoCommand(
        videoId, title, channelName, durationSeconds, language, transcriptId);
  }
}
