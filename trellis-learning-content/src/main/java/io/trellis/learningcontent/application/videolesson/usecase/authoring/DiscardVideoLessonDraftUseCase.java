package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import java.time.Clock;
import java.util.OptionalLong;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Drops the unsaved work. A lesson that was never saved has nothing else, so it goes with it. */
@Service
@RequiredArgsConstructor
public class DiscardVideoLessonDraftUseCase {
  private final VideoLessonRepository lessonRepository;
  private final VideoLessonLoader lessons;
  private final Clock clock;

  /**
   * @return the version the lesson is at now, or empty when it was deleted
   */
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Transactional
  @Observed(name = "video-lesson.draft.discard")
  public OptionalLong execute(
      final RequestContext ctx, final String id, final long expectedVersion) {
    final VideoLesson lesson = lessons.requireOwnedAt(ctx, id, expectedVersion);

    if (!lesson.isSaved()) {
      if (!lessonRepository.deleteUnsaved(lesson.id(), expectedVersion)) {
        throw VideoLessonErrors.versionMismatch(id, expectedVersion);
      }
      return OptionalLong.empty();
    }
    if (!lesson.hasDraft()) {
      return OptionalLong.of(lesson.version());
    }

    final VideoLesson next = lesson.withoutDraft(DatabaseInstants.now(clock));
    if (!lessonRepository.dropDraft(next)) {
      throw VideoLessonErrors.versionMismatch(id, expectedVersion);
    }
    return OptionalLong.of(next.version());
  }
}
