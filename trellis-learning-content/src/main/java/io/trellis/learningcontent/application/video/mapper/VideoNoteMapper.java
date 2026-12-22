package io.trellis.learningcontent.application.video.mapper;

import io.trellis.learningcontent.application.video.view.VideoNoteView;
import io.trellis.learningcontent.domain.video.model.VideoNote;

public final class VideoNoteMapper {
  private VideoNoteMapper() {}

  public static VideoNoteView toVideoNoteView(final VideoNote note) {
    return new VideoNoteView(
        String.valueOf(note.id()),
        note.videoId().value(),
        note.atMs(),
        note.body(),
        note.createdAt(),
        note.updatedAt(),
        note.version());
  }
}
