package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.util.Collection;

/**
 * Counts over assigned students; former members are left out. A student given two assignments
 * counts in both.
 */
public record AssignmentFigures(int students, int started, int completed, int overdue) {
  public static final AssignmentFigures NONE = new AssignmentFigures(0, 0, 0, 0);
  private static final int PERCENT = 100;

  public static AssignmentFigures of(final Collection<AssignedStudent> roster) {
    int students = 0;
    int started = 0;
    int completed = 0;
    int overdue = 0;
    for (final AssignedStudent student : roster) {
      if (student.formerMember()) {
        continue;
      }
      students++;
      started += student.started() ? 1 : 0;
      completed += student.status().isCompleted() ? 1 : 0;
      overdue += student.status() == RosterStatus.OVERDUE ? 1 : 0;
    }
    return new AssignmentFigures(students, started, completed, overdue);
  }

  public AssignmentFigures plus(final AssignmentFigures other) {
    return new AssignmentFigures(
        students + other.students,
        started + other.started,
        completed + other.completed,
        overdue + other.overdue);
  }

  /** Whole percent of assigned students who finished, or null when nobody is assigned. */
  public Integer completionRate() {
    return students == 0 ? null : (int) Math.round((double) completed * PERCENT / students);
  }
}
