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
import io.trellis.learningcontent.application.videolesson.support.OwnedClasses;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** The video lessons given to one of the caller's classes, archived or not, newest first. */
@Service
@RequiredArgsConstructor
public class ListClassVideoAssignmentsUseCase {
  public static final int DEFAULT_FIRST = 20;
  private static final int MAX_FIRST = 100;

  private final OwnedClasses ownedClasses;
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentViews views;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.list-of-class")
  public CursorPage<VideoAssignmentView> execute(
      final RequestContext ctx, final String classId, final int first, final String after) {
    final long id = ownedClasses.requireOwned(ctx, classId);
    final CursorPage<VideoAssignment> page =
        assignmentRepository.pageOfClass(id, after, Math.clamp(first, 1, MAX_FIRST));

    return new CursorPage<>(
        views.of(page.items(), DatabaseInstants.now(clock)), page.nextCursor(), page.hasNext());
  }
}
