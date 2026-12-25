package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonView;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetVideoLessonUseCase {
  private final VideoLessonRepository lessonRepository;
  private final VideoLessonLoader lessons;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  // One snapshot: the draft and the saved content are read apart from the version they belong to.
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-lesson.get")
  public VideoLessonView execute(final RequestContext ctx, final String id) {
    final VideoLesson lesson = lessons.requireOwned(ctx, id);
    return VideoLessonMapper.toVideoLessonView(
        lesson,
        lesson.isSaved() ? lessonRepository.findRevision(lesson).orElse(null) : null,
        lesson.hasDraft() ? lessonRepository.findDraft(lesson.id()).orElse(null) : null);
  }
}
