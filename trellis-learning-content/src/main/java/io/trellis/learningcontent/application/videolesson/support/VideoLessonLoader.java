package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import java.util.Optional;
import java.util.function.LongFunction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds the caller's own lesson. Another teacher's lesson and a missing one answer the same 404.
 */
@Service
@RequiredArgsConstructor
public class VideoLessonLoader {
  private final VideoLessonRepository lessonRepository;

  public VideoLesson requireOwned(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, lessonRepository::findById);
  }

  /**
   * The same, holding the row until the transaction ends. It must be the transaction's first read
   * of the lesson.
   */
  public VideoLesson requireOwnedForUpdate(final RequestContext ctx, final String id) {
    return requireOwned(ctx, id, lessonRepository::lockById);
  }

  private VideoLesson requireOwned(
      final RequestContext ctx, final String id, final LongFunction<Optional<VideoLesson>> find) {
    final Long ownerId = LessonOwners.ownerId(ctx);
    final long lessonId;
    try {
      lessonId = EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.lessonNotFound(id);
    }
    return find.apply(lessonId)
        .filter(lesson -> lesson.isOwnedBy(ownerId))
        .orElseThrow(() -> VideoLessonErrors.lessonNotFound(id));
  }

  /** The lesson as the editor last read it, or 412. */
  public VideoLesson requireOwnedAt(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final VideoLesson lesson = requireOwned(ctx, id);
    if (lesson.version() != expectedVersion) {
      throw VideoLessonErrors.versionMismatch(id, expectedVersion);
    }
    return lesson;
  }
}
