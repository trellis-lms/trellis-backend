package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import java.util.List;
import java.util.Map;

/**
 * Implemented by each module that gives work to students (exam rounds here, video assignments in
 * learning content); the app merges what they return into one list, a page at a time.
 */
public interface AssignmentFeed {
  /** The kind of every line this feed gives. */
  AssignmentKind kind();

  /**
   * Where the lines the student may see stand, in {@link AssignmentPlace#ORDER}: at most {@code
   * limit + 1} of them, the extra one telling that more follow.
   *
   * @param group null for every group
   * @param after the line the page follows, of any kind; null for the first page
   */
  List<AssignmentPlace> placesOf(
      Long studentId, AssignmentGroup group, AssignmentPlace after, int limit);

  /** The lines of these ids, in any order; the ids come from {@link #placesOf}. */
  List<AssignmentItem> itemsOf(Long studentId, List<Long> ids);

  /** How many lines the student sees in each group; a group with none may be absent. */
  Map<AssignmentGroup, Long> countsOf(Long studentId);
}
