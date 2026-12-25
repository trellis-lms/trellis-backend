package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import io.trellis.learningcontent.domain.videolesson.policy.LessonOverview;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Assignments with their students, read in one batch however many lessons there are. */
@Service
@RequiredArgsConstructor
public class LessonOverviews {
  private final VideoAssignmentRepository assignmentRepository;
  private final AssignmentRoster roster;

  public record Given(
      List<VideoAssignment> assignments, Map<Long, List<AssignedStudent>> rosters) {}

  public Given givenBy(final long ownerId, final Instant now) {
    final List<VideoAssignment> assignments = assignmentRepository.ofOwner(ownerId);
    return new Given(assignments, roster.studentsOf(assignments, now));
  }

  /** The assignments and students of these lessons only, in one read each. */
  public Given givenFor(final Collection<Long> lessonIds, final Instant now) {
    final List<VideoAssignment> assignments = assignmentRepository.ofLessons(lessonIds);
    return new Given(assignments, roster.studentsOf(assignments, now));
  }

  /** The teacher's lessons with a student past a due date, from past-due assignments alone. */
  public List<Long> overdueLessonsOf(final long ownerId, final Instant now) {
    final List<VideoAssignment> pastDue = assignmentRepository.pastDueOfOwner(ownerId, now);
    final Map<Long, List<AssignedStudent>> rosters = roster.studentsOf(pastDue, now);
    return pastDue.stream()
        .filter(assignment -> AssignmentFigures.of(rosters.get(assignment.id())).overdue() > 0)
        .map(VideoAssignment::lessonId)
        .distinct()
        .toList();
  }

  public List<LessonOverview> of(
      final List<VideoLesson> lessons, final Given given, final Instant now) {
    final Map<Long, List<VideoAssignment>> byLesson =
        given.assignments().stream().collect(Collectors.groupingBy(VideoAssignment::lessonId));
    return lessons.stream()
        .map(
            lesson ->
                LessonOverview.of(
                    lesson, byLesson.getOrDefault(lesson.id(), List.of()), given.rosters(), now))
        .toList();
  }
}
