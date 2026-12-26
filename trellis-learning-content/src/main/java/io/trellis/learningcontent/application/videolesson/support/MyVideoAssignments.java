package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds an assignment of the signed-in student. Whoever is not assigned, a removed student
 * included, gets the same 404 as for an unknown id. An assigned student is told when it was
 * cancelled.
 */
@Service
@RequiredArgsConstructor
public class MyVideoAssignments {
  private final VideoAssignmentRepository assignmentRepository;
  private final VideoAssignmentWorkRepository workRepository;
  private final VideoLessonRepository lessonRepository;
  private final ClassRoster classRoster;

  /**
   * @param className the first class the student reaches it through, an active one if any
   * @param writable false when every such class is archived
   */
  public record Mine(
      VideoAssignment assignment, long studentId, String className, boolean writable) {}

  public Mine require(final RequestContext ctx, final String id) {
    final long studentId =
        ActorIds.userIdOf(ctx.actor()).orElseThrow(() -> VideoLessonErrors.assignmentNotFound(id));
    final long assignmentId;
    try {
      assignmentId = EntityIds.parse(id);
    } catch (IllegalArgumentException malformed) {
      throw VideoLessonErrors.assignmentNotFound(id);
    }
    final VideoAssignment assignment =
        assignmentRepository
            .findById(assignmentId)
            .orElseThrow(() -> VideoLessonErrors.assignmentNotFound(id));

    final List<ClassMembership> memberships =
        classRoster.activeClassesOf(List.of(studentId)).stream()
            .filter(membership -> assignment.classIds().contains(membership.classId()))
            .toList();
    // Nobody who joined after a cancellation was ever given the assignment.
    final Instant joinedBy =
        assignment.isCancelled() && assignment.cancelledAt().isBefore(assignment.dueAt())
            ? assignment.cancelledAt()
            : assignment.dueAt();
    final boolean assigned =
        !memberships.isEmpty()
            && (memberships.stream()
                    .anyMatch(membership -> !membership.joinedAt().isAfter(joinedBy))
                || workRepository.find(assignment.id(), studentId).isPresent());
    if (!assigned) {
      throw VideoLessonErrors.assignmentNotFound(id);
    }
    if (assignment.isCancelled()) {
      throw VideoLessonErrors.assignmentCancelled(id);
    }

    final Map<Long, ClassHead> heads =
        classRoster.classes(memberships.stream().map(ClassMembership::classId).toList());
    final List<ClassHead> ordered =
        assignment.classIds().stream()
            .filter(heads::containsKey)
            .map(heads::get)
            .collect(Collectors.toList());
    final ClassHead shown =
        ordered.stream().filter(head -> !head.archived()).findFirst().orElse(ordered.getFirst());
    return new Mine(assignment, studentId, shown.name(), !shown.archived());
  }

  /** The revision the assignment pins. */
  public LessonContent contentOf(final VideoAssignment assignment) {
    final VideoLesson lesson = lessonRepository.findById(assignment.lessonId()).orElseThrow();
    return lessonRepository.findRevision(lesson, assignment.lessonRevision()).orElseThrow();
  }
}
