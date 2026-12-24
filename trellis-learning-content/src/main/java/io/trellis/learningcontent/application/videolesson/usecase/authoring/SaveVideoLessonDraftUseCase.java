package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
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
import io.trellis.learningcontent.application.videolesson.view.LessonDraftView;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the editor's unsaved work. What classes get does not change until the lesson is saved. */
@Service
@RequiredArgsConstructor
public class SaveVideoLessonDraftUseCase {
  private final VideoLessonRepository lessonRepository;
  private final VideoLessonLoader lessons;
  private final LessonContentChecks contentChecks;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Transactional
  @Observed(name = "video-lesson.draft.save")
  public LessonDraftView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final LessonContent draft) {
    final VideoLesson lesson = lessons.requireOwnedAt(ctx, id, expectedVersion);
    contentChecks.requireDraft(lesson, draft);

    final VideoLesson next = lesson.withDraft(draft, DatabaseInstants.now(clock));
    if (!lessonRepository.saveDraft(next, draft)) {
      throw VideoLessonErrors.versionMismatch(id, expectedVersion);
    }
    return VideoLessonMapper.toLessonDraftView(next);
  }
}
