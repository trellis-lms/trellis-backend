package io.trellis.learningcontent.web.rest.dto.library;

import io.trellis.learningcontent.application.video.usecase.library.ImportVideoLibraryCommand;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** Body of {@code POST /api/video-study/me/import}: the browser's data, uploaded once. */
public record ImportVideoLibraryRequest(
    @NotNull List<ImportedVideo> videos, List<ImportedNote> notes) {

  public ImportVideoLibraryCommand toCommand() {
    return new ImportVideoLibraryCommand(
        videos.stream()
            .map(
                video ->
                    video == null
                        ? null
                        : new ImportVideoLibraryCommand.Video(
                            video.videoId(),
                            video.title(),
                            video.channelName(),
                            video.durationSeconds(),
                            video.language(),
                            video.lastOpenedAt()))
            .toList(),
        notes == null
            ? List.of()
            : notes.stream()
                .map(
                    note ->
                        note == null
                            ? null
                            : new ImportVideoLibraryCommand.Note(
                                note.videoId(), note.atMs(), note.body(), note.createdAt()))
                .toList());
  }

  public record ImportedVideo(
      @NotNull String videoId,
      @NotNull String title,
      String channelName,
      Integer durationSeconds,
      String language,
      @NotNull Instant lastOpenedAt) {}

  public record ImportedNote(
      @NotNull String videoId,
      @NotNull Long atMs,
      @NotNull String body,
      @NotNull Instant createdAt) {}
}
