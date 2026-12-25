package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.LessonContentChecks;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves the lesson as a new revision and leaves earlier ones as they are. A repeated save names a
 * version that is gone, so it is refused instead of making a second revision.
 */
@Service
@RequiredArgsConstructor
public class SaveVideoLessonRevisionUseCase {
  static final String AUDIT_ACTION = "video-lesson.saved";

  private final VideoLessonRepository lessonRepository;
  private final VideoLessonLoader lessons;
  private final LessonContentChecks contentChecks;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Transactional
  @Audited(action = AUDIT_ACTION, aggregateType = VideoLesson.AGGREGATE_TYPE, aggregateId = "#id")
  @Observed(name = "video-lesson.save")
  public VideoLessonView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final LessonContent content) {
    final VideoLesson lesson = lessons.requireOwnedAt(ctx, id, expectedVersion);
    contentChecks.requireSave(lesson, content);

    final LessonContent tidied = content.tidied();
    final Instant now = DatabaseInstants.now(clock);
    final VideoLesson next = lesson.saved(tidied, now);
    if (!lessonRepository.saveRevision(next, tidied, now)) {
      throw VideoLessonErrors.versionMismatch(id, expectedVersion);
    }
    return VideoLessonMapper.toVideoLessonView(next, tidied, null);
  }
}
