package io.trellis.learningcontent.infrastructure.persistence.videolesson;

import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentReminderRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentReminder;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaVideoAssignmentReminderRepository implements VideoAssignmentReminderRepository {
  private final VideoAssignmentReminderJpaRepository reminders;

  @Override
  public AssignmentReminder add(final AssignmentReminder reminder) {
    final VideoAssignmentReminderEntity row = new VideoAssignmentReminderEntity();
    row.setAssignmentId(reminder.assignmentId());
    row.setText(reminder.text());
    row.setSentBy(reminder.sentBy());
    row.setSentAt(reminder.sentAt());
    row.setRecipientIds(reminder.recipientIds());
    return VideoAssignmentEntities.toAssignmentReminder(reminders.save(row));
  }

  @Override
  public List<AssignmentReminder> of(final long assignmentId) {
    return reminders.findOfAssignment(assignmentId).stream()
        .map(VideoAssignmentEntities::toAssignmentReminder)
        .toList();
  }
}
