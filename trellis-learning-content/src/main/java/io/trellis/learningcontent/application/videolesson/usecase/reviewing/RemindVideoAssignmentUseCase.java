package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.Audited;
import io.trellis.common.aop.Idempotent;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentReminderRepository;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentNotices;
import io.trellis.learningcontent.application.videolesson.view.CreatedAssignmentReminderView;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentReminder;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.ReminderRules;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reminds chosen students who have not finished. Nothing is sent when one of them cannot be. */
@Service
@RequiredArgsConstructor
public class RemindVideoAssignmentUseCase {
  static final String AUDIT_ACTION = "video-assignment.reminded";

  private final VideoAssignmentLoader assignments;
  private final AssignmentRoster roster;
  private final VideoAssignmentReminderRepository reminderRepository;
  private final VideoAssignmentNotices notices;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.MANAGE)
  @Idempotent(key = "#idempotencyKey == null ? null : #ctx.actor().id() + '/' + #idempotencyKey")
  @Transactional
  @Audited(
      action = AUDIT_ACTION,
      aggregateType = VideoAssignment.AGGREGATE_TYPE,
      aggregateId = "#id")
  @Observed(name = "video-assignment.remind")
  public CreatedAssignmentReminderView execute(
      final RequestContext ctx,
      final String id,
      final List<String> studentIds,
      final String text,
      final String idempotencyKey) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    final String message = text == null ? "" : text.strip();
    final Violations violations = new Violations();
    ReminderRules.check(studentIds, message, violations);
    violations.throwIfAny();

    final Instant now = DatabaseInstants.now(clock);
    if (assignment.opensAt().isAfter(now)) {
      throw VideoLessonErrors.notOpen(id, assignment.opensAt());
    }
    final Map<Long, AssignedStudent> students =
        roster.studentsOf(List.of(assignment), now).get(assignment.id()).stream()
            .filter(student -> !student.formerMember())
            .collect(Collectors.toMap(AssignedStudent::studentId, Function.identity()));
    if (students.values().stream().allMatch(student -> student.status().isFinished())) {
      throw VideoLessonErrors.allFinished(id);
    }
    final Map<Long, AssignedStudent> chosen = new LinkedHashMap<>();
    for (final String studentId : studentIds) {
      final AssignedStudent student = students.get(idOf(studentId));
      if (student == null) {
        throw VideoLessonErrors.studentNotFound(studentId);
      }
      if (student.status().isFinished()) {
        throw VideoLessonErrors.studentFinished(studentId);
      }
      chosen.put(student.studentId(), student);
    }

    final AssignmentReminder reminder =
        reminderRepository.add(
            new AssignmentReminder(
                null,
                assignment.id(),
                message,
                assignment.ownerId(),
                now,
                List.copyOf(chosen.keySet())));
    notices.reminded(ctx, assignment, reminder.recipientIds(), message, reminder.id(), now);
    return new CreatedAssignmentReminderView(
        String.valueOf(reminder.id()), reminder.recipientIds().size(), now);
  }

  private static Long idOf(final String studentId) {
    try {
      return EntityIds.parse(studentId);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.studentNotFound(studentId);
    }
  }
}
