package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonStatus;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * What the teacher's list says about a lesson beside its content.
 *
 * @param current the active assignment due first, else the one that ended last; null when never
 *     given to a class
 * @param figures over every assignment
 */
public record LessonOverview(
    VideoLesson lesson,
    LessonStatus status,
    VideoAssignment current,
    int assignments,
    AssignmentFigures figures) {

  /**
   * @param assignments those of this lesson
   * @param rosters students by assignment id
   */
  public static LessonOverview of(
      final VideoLesson lesson,
      final List<VideoAssignment> assignments,
      final Map<Long, List<AssignedStudent>> rosters,
      final Instant now) {
    final Comparator<VideoAssignment> byDue =
        Comparator.comparing(VideoAssignment::dueAt).thenComparing(VideoAssignment::id);
    final VideoAssignment current =
        assignments.stream()
            .filter(assignment -> assignment.isLive(now))
            .min(byDue)
            .orElseGet(() -> assignments.stream().max(byDue).orElse(null));
    final AssignmentFigures figures =
        assignments.stream()
            .map(assignment -> AssignmentFigures.of(rosters.get(assignment.id())))
            .reduce(AssignmentFigures.NONE, AssignmentFigures::plus);
    return new LessonOverview(
        lesson, statusOf(lesson, current, now), current, assignments.size(), figures);
  }

  private static LessonStatus statusOf(
      final VideoLesson lesson, final VideoAssignment current, final Instant now) {
    if (!lesson.isSaved()) {
      return LessonStatus.DRAFT;
    }
    if (current == null) {
      return LessonStatus.UNASSIGNED;
    }
    return current.isLive(now) ? LessonStatus.ACTIVE : LessonStatus.ENDED;
  }
}
