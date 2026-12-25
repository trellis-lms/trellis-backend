package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.page.CursorPage;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Every assignment of one of the caller's lessons, newest first. */
@Service
@RequiredArgsConstructor
public class ListLessonAssignmentsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final VideoLessonLoader lessons;
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentViews views;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.list-of-lesson")
  public CursorPage<VideoAssignmentView> execute(
      final RequestContext ctx, final String lessonId, final int first, final String after) {
    final VideoLesson lesson = lessons.requireOwned(ctx, lessonId);
    final CursorPage<VideoAssignment> page =
        assignmentRepository.pageOfLesson(lesson.id(), after, Math.clamp(first, 1, MAX_FIRST));

    return new CursorPage<>(
        views.of(page.items(), DatabaseInstants.now(clock)), page.nextCursor(), page.hasNext());
  }
}
