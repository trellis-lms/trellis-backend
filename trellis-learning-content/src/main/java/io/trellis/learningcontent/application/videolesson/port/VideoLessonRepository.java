package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface VideoLessonRepository {
  /** Stores a never-saved lesson with its draft and returns it with its id. */
  VideoLesson create(VideoLesson lesson, LessonContent draft);

  Optional<VideoLesson> findById(long id);

  /** The lessons that exist among the ids, in any order. */
  List<VideoLesson> findByIds(Collection<Long> ids);

  /** The same, holding the row until the transaction ends. */
  Optional<VideoLesson> lockById(long id);

  /** How many lessons the teacher has in each language, languages in order. */
  Map<String, Integer> countByLanguage(long ownerId);

  Optional<LessonContent> findDraft(long id);

  /** The last saved content. */
  Optional<LessonContent> findRevision(VideoLesson lesson);

  Optional<LessonContent> findRevision(VideoLesson lesson, int number);

  /**
   * Writes the next state with its draft. False when the stored version is no longer the one before
   * {@code next.version()}; nothing is written then.
   */
  boolean saveDraft(VideoLesson next, LessonContent draft);

  /** Drops the draft of a saved lesson, under the same version guard. */
  boolean dropDraft(VideoLesson next);

  /** Appends revision {@code next.latestRevision()} and drops the draft, under the same guard. */
  boolean saveRevision(VideoLesson next, LessonContent content, Instant now);

  /** Deletes a lesson that was never saved, under the same guard. */
  boolean deleteUnsaved(long id, long expectedVersion);

  /** Not an edit of the content, so neither the version nor the list order changes. */
  void setEmbedRefused(long id, boolean refused);
}
