package io.trellis.learningcontent.application.video.port;

import io.trellis.learningcontent.domain.video.model.VideoNote;
import io.trellis.learningcontent.domain.video.value.ImportedVideoNote;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Port to {@code video_note}. Runs inside the caller's transaction. */
public interface VideoNoteRepository {

  VideoNote create(VideoNote draft);

  /** The note only if it belongs to the learner; another learner's note is simply absent. */
  Optional<VideoNote> findOwned(long id, Long learnerId);

  /** Writes {@code next} if the stored version is still {@code next.version() - 1}. */
  void update(VideoNote next);

  /** False when there was no such note of this learner. */
  boolean delete(long id, Long learnerId);

  /**
   * Adds the notes the learner does not already have (same video, point and text). The unique index
   * decides, so two concurrent imports cannot both add the same note.
   */
  int importNotes(Long learnerId, List<ImportedVideoNote> notes, Instant now);
}
