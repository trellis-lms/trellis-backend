package io.trellis.learningcontent.application.videolesson.usecase.assigning;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentNotices;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.support.VideoLessonLoader;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRules;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Moves the due date of an assignment. Whether work is late is read against the current date, so
 * nothing stored changes for the students. The same date again does nothing.
 */
@Service
@RequiredArgsConstructor
public class ChangeVideoAssignmentDueUseCase {
  static final String AUDIT_ACTION = "video-assignment.due-changed";

  private final VideoAssignmentLoader assignments;
  private final ClassRoster classRoster;
  private final VideoLessonLoader lessons;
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
  @Observed(name = "video-assignment.change-due")
  public VideoAssignmentView execute(
      final RequestContext ctx, final String id, final Instant requested) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    if (assignment.isCancelled()) {
      throw VideoLessonErrors.assignmentCancelled(id);
    }
    final Instant dueAt = requested.truncatedTo(ChronoUnit.MICROS);
    final Violations violations = new Violations();
    AssignmentRules.checkDue(assignment.opensAt(), dueAt, DatabaseInstants.now(clock), violations);
    violations.throwIfAny();
    // Lock order as when giving a lesson: classes, then the lesson. A later date can bring back a
    // blocker of archiving and a second live assignment, so both are held.
    if (classRoster.lockClasses(assignment.classIds()).values().stream()
        .allMatch(ClassHead::archived)) {
      throw VideoLessonErrors.classesArchived(id);
    }
    if (dueAt.equals(assignment.dueAt())) {
      return views.of(List.of(assignment), DatabaseInstants.now(clock)).getFirst();
    }

    lessons.requireOwnedForUpdate(ctx, String.valueOf(assignment.lessonId()));
    final Instant now = DatabaseInstants.now(clock);
    requireNoOtherLive(assignment, now);
    if (!assignmentRepository.changeDue(assignment.id(), assignment.version(), dueAt)) {
      throw VideoLessonErrors.assignmentChanged(id);
    }
    final VideoAssignment changed = assignment.dueOn(dueAt);
    notices.dueChanged(ctx, changed, now);
    return views.of(List.of(changed), now).getFirst();
  }

  /** A class has one live assignment of a lesson; a new date must not give it a second one. */
  private void requireNoOtherLive(final VideoAssignment assignment, final Instant now) {
    final List<VideoAssignment> blocking =
        assignmentRepository.ofLesson(assignment.lessonId()).stream()
            .filter(other -> !other.id().equals(assignment.id()))
            .filter(other -> other.isLive(now) && other.isGivenToAnyOf(assignment.classIds()))
            .toList();
    if (blocking.isEmpty()) {
      return;
    }
    final var heads = classRoster.classes(assignment.classIds());
    final List<String> names =
        assignment.classIds().stream()
            .filter(
                classId -> blocking.stream().anyMatch(other -> other.classIds().contains(classId)))
            .map(classId -> heads.get(classId).name())
            .toList();
    throw VideoLessonErrors.alreadyGiven(
        names, blocking.stream().map(VideoAssignment::dueAt).max(Instant::compareTo).orElseThrow());
  }
}
