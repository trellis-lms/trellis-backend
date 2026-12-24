package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.learningcontent.domain.videolesson.model.AssignmentReminder;
import java.util.List;

public interface VideoAssignmentReminderRepository {
  AssignmentReminder add(AssignmentReminder reminder);

  /** Oldest first. */
  List<AssignmentReminder> of(long assignmentId);
}
