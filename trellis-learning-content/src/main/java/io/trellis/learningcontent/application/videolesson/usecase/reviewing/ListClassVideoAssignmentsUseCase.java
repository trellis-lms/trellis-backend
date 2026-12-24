package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.LessonOwners;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** The video lessons given to one of the caller's classes, archived or not, newest first. */
@Service
@RequiredArgsConstructor
public class ListClassVideoAssignmentsUseCase {
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentViews views;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.list-of-class")
  public List<VideoAssignmentView> execute(final RequestContext ctx, final String classId) {
    final Long ownerId = LessonOwners.ownerId(ctx);
    final long id;
    try {
      id = EntityIds.parse(classId);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.classNotFound(classId);
    }
    final ClassHead head = classRoster.classes(List.of(id)).get(id);
    if (head == null || !head.ownerId().equals(ownerId)) {
      throw VideoLessonErrors.classNotFound(classId);
    }
    return views.of(assignmentRepository.ofClass(id), DatabaseInstants.now(clock));
  }
}
