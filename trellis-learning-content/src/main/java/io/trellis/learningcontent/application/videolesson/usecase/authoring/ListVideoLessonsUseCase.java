package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonFilter;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonQueries;
import io.trellis.learningcontent.application.videolesson.support.LessonOwners;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonCardView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListVideoLessonsUseCase {
  private final VideoLessonQueries queries;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true)
  @Observed(name = "video-lesson.list")
  public CursorPage<VideoLessonCardView> execute(
      final RequestContext ctx, final VideoLessonFilter filter) {
    return queries.page(LessonOwners.ownerId(ctx), filter);
  }
}
