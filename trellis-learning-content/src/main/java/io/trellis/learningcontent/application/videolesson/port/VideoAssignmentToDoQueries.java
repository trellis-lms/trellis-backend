package io.trellis.learningcontent.application.videolesson.port;

import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The video lessons on one student's to-do list, filtered, ordered and counted in the database.
 * Which group a lesson is in is decided as the student's line about it decides it.
 */
public interface VideoAssignmentToDoQueries {
  /**
   * @param joinedAt when the student joined each class they are an active member of
   * @param openClassIds those of the classes that are not archived
   * @param handedInRoundIds lesson exams that ask nothing more of the student
   * @param missedRoundIds lesson exams the student can no longer hand in
   */
  record Scope(
      long studentId,
      Map<Long, Instant> joinedAt,
      Set<Long> openClassIds,
      Set<Long> handedInRoundIds,
      Set<Long> missedRoundIds,
      Instant now) {}

  /** At most {@code limit + 1} lessons after {@code after}, soonest due first. */
  List<AssignmentPlace> places(
      Scope scope, AssignmentGroup group, AssignmentPlace after, int limit);

  Map<AssignmentGroup, Long> counts(Scope scope);

  /** Lessons the student finished, the exam included. */
  long completedCount(Scope scope);

  /** The exams of the lessons whose steps the student has done. */
  List<Long> examsOfCompleted(long studentId);
}
