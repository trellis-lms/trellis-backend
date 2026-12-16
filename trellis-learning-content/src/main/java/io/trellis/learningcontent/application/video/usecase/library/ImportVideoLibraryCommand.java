package io.trellis.learningcontent.application.video.usecase.library;

import java.time.Instant;
import java.util.List;

/** Browser-held study data uploaded once when the library moved to the server. */
public record ImportVideoLibraryCommand(List<Video> videos, List<Note> notes) {
  public ImportVideoLibraryCommand {
    videos = videos == null ? List.of() : List.copyOf(videos);
    notes = notes == null ? List.of() : List.copyOf(notes);
  }

  public record Video(
      String videoId,
      String title,
      String channelName,
      Integer durationSeconds,
      String language,
      Instant lastOpenedAt) {}

  public record Note(String videoId, Long atMs, String body, Instant createdAt) {}
}
