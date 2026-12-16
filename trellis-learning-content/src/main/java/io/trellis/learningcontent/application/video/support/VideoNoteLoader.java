package io.trellis.learningcontent.application.video.support;

import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoErrors;
import io.trellis.learningcontent.application.video.port.VideoNoteRepository;
import io.trellis.learningcontent.domain.video.model.VideoNote;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Loads a note the caller owns by its wire id. A collaborator, not a use case: unknown, malformed
 * and another learner's all answer the same not-found, so a note's existence is never confirmed.
 */
@Service
@RequiredArgsConstructor
public class VideoNoteLoader {
  private final VideoNoteRepository notes;

  public VideoNote requireOwned(final Long learnerId, final String id) {
    final long noteId;
    try {
      noteId = EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoErrors.noteNotFound(id);
    }
    return notes.findOwned(noteId, learnerId).orElseThrow(() -> VideoErrors.noteNotFound(id));
  }
}
