package io.trellis.learningcontent.application.videolesson.usecase.assigning;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentNotices;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes an assignment away from its students. Nothing is deleted: the teacher still reads the
 * progress, students keep their review cards and streak, and an exam that ends the lesson stays.
 */
@Service
@RequiredArgsConstructor
public class CancelVideoAssignmentUseCase {
  static final String AUDIT_ACTION = "video-assignment.cancelled";

  private final VideoAssignmentLoader assignments;
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentNotices notices;
  private final VideoAssignmentViews views;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = VideoAssignment.AGGREGATE_TYPE,
      aggregateId = "#id")
  @Observed(name = "video-assignment.cancel")
  public VideoAssignmentView execute(final RequestContext ctx, final String id) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    if (assignment.isCancelled()) {
      throw VideoLessonErrors.assignmentCancelled(id);
    }
    // Held, so no class is archived between this check and the notices.
    if (classRoster.lockClasses(assignment.classIds()).values().stream()
        .allMatch(ClassHead::archived)) {
      throw VideoLessonErrors.classesArchived(id);
    }
    final Instant now = DatabaseInstants.now(clock);
    if (!assignmentRepository.cancel(assignment.id(), assignment.version(), now)) {
      throw VideoLessonErrors.assignmentChanged(id);
    }
    notices.cancelled(ctx, assignment, now);
    return views.of(List.of(assignments.requireOwned(ctx, id)), now).getFirst();
  }
}
