package io.trellis.learningcontent.infrastructure.persistence.video;

import io.trellis.learningcontent.application.video.view.LibraryVideoView;
import io.trellis.learningcontent.application.video.view.VideoNoteView;

/** Turns library and note rows into the views the application layer reads. */
final class VideoLibraryEntityMapper {
  private VideoLibraryEntityMapper() {}

  static LibraryVideoView toLibraryVideoView(final VideoLibraryEntryEntity row) {
    return new LibraryVideoView(
        row.getYoutubeVideoId(),
        row.getTitle(),
        row.getChannelName(),
        row.getDurationSeconds(),
        row.getLanguage(),
        row.getTranscriptId() == null ? null : String.valueOf(row.getTranscriptId()),
        row.getResumePositionMs(),
        row.getLastOpenedAt(),
        row.getVersion());
  }

  static VideoNoteView toVideoNoteView(final VideoNoteEntity row) {
    return new VideoNoteView(
        String.valueOf(row.getId()),
        row.getYoutubeVideoId(),
        row.getAtMs(),
        row.getBody(),
        row.getCreatedAt(),
        row.getUpdatedAt(),
        row.getVersion());
  }
}
