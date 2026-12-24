package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores what the editor's player saw: whether the video may be played inside another page. Only
 * the browser learns this.
 */
@Service
@RequiredArgsConstructor
public class RecordVideoLessonEmbeddingUseCase {
  private final VideoLessonRepository lessonRepository;
  private final VideoLessonLoader lessons;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Transactional
  @Observed(name = "video-lesson.embedding")
  public void execute(final RequestContext ctx, final String id, final boolean refused) {
    final VideoLesson lesson = lessons.requireOwned(ctx, id);
    if (lesson.embedRefused() != refused) {
      lessonRepository.setEmbedRefused(lesson.id(), refused);
    }
  }
}
