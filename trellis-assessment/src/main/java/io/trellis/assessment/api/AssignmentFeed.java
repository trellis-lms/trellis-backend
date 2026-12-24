package io.trellis.assessment.api;

import java.util.List;

/**
 * Implemented by each module that gives work to students (exam rounds here, video assignments
 * later); the app merges what they return into one list.
 */
public interface AssignmentFeed {
  /** Everything given to the student that they may see, in any order. */
  List<AssignmentItem> assignmentsOf(Long studentId);
}
