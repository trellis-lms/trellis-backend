package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.AssignmentStatus;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRosters;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The video lessons on a student's to-do list, in a fixed number of queries. Work is still taken
 * after the due date, so a lesson stays to do; it is missed when its exam was missed, or when every
 * class of the student that has it is archived.
 */
@Service
@RequiredArgsConstructor
public class VideoAssignmentFeed implements AssignmentFeed {
  private final VideoAssignmentRepository assignmentRepository;
  private final ClassRoster classRoster;
  private final LessonQuizzes quizzes;
  private final Clock clock;

  @Override
  // With the feature off the lessons cannot be opened, so the list goes without them.
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS, fallback = "none")
  public List<AssignmentItem> assignmentsOf(final Long studentId) {
    final List<ClassMembership> memberships = classRoster.activeClassesOf(List.of(studentId));
    if (memberships.isEmpty()) {
      return List.of();
    }
    final List<Long> classIds = memberships.stream().map(ClassMembership::classId).toList();
    final List<VideoAssignment> assignments = assignmentRepository.ofClasses(classIds);
    if (assignments.isEmpty()) {
      return List.of();
    }
    final List<Long> ids = assignments.stream().map(VideoAssignment::id).toList();
    final Map<Long, AssignmentProgress> progress =
        assignmentRepository.progressOfStudent(studentId, ids).stream()
            .collect(Collectors.toMap(AssignmentProgress::assignmentId, Function.identity()));
    final Map<Long, VideoAssignmentHeading> headings = assignmentRepository.headingsOf(ids);
    final Map<Long, ClassHead> heads = classRoster.classes(classIds);
    final List<AssignmentRosters.Member> members =
        memberships.stream()
            .map(
                membership ->
                    new AssignmentRosters.Member(
                        membership.classId(), studentId, membership.joinedAt()))
            .toList();
    final Instant now = DatabaseInstants.now(clock);
    final Map<Long, Map<Long, QuizStanding>> standings =
        quizzes.standingsOf(assignments, List.of(studentId));

    return assignments.stream()
        .map(
            assignment -> {
              final AssignmentProgress row = progress.get(assignment.id());
              return AssignmentRosters.of(
                      assignment,
                      members,
                      row == null ? List.of() : List.of(row),
                      standings.getOrDefault(assignment.id(), Map.of()),
                      now)
                  .stream()
                  .filter(student -> !student.formerMember())
                  .findFirst()
                  .map(
                      student ->
                          toItem(
                              assignment,
                              student,
                              row != null,
                              shownClass(assignment, memberships, heads),
                              headings.get(assignment.id()),
                              now))
                  .orElse(null);
            })
        .filter(Objects::nonNull)
        .toList();
  }

  @SuppressWarnings("unused")
  private List<AssignmentItem> none(final Long studentId) {
    return List.of();
  }

  /** The first class the student reaches it through, an active one if there is one. */
  private static ClassHead shownClass(
      final VideoAssignment assignment,
      final List<ClassMembership> memberships,
      final Map<Long, ClassHead> heads) {
    final List<ClassHead> mine =
        assignment.classIds().stream()
            .filter(
                classId ->
                    memberships.stream()
                        .anyMatch(membership -> membership.classId().equals(classId)))
            .map(heads::get)
            .toList();
    return mine.stream().filter(head -> !head.archived()).findFirst().orElse(mine.getFirst());
  }

  private static AssignmentItem toItem(
      final VideoAssignment assignment,
      final AssignedStudent student,
      final boolean started,
      final ClassHead shown,
      final VideoAssignmentHeading heading,
      final Instant now) {
    final boolean completed = student.finishedAt() != null;
    final boolean examMissed = student.status() == RosterStatus.QUIZ_MISSED;
    final boolean open = !assignment.opensAt().isAfter(now);
    final AssignmentStatus status;
    if (completed) {
      status = AssignmentStatus.HANDED_IN;
    } else if (examMissed || shown.archived()) {
      status = AssignmentStatus.MISSED;
    } else if (!open) {
      status = AssignmentStatus.UPCOMING;
    } else {
      status = started ? AssignmentStatus.IN_PROGRESS : AssignmentStatus.TO_DO;
    }

    return new AssignmentItem(
        AssignmentKind.VIDEO,
        String.valueOf(assignment.id()),
        heading.title(),
        heading.channelName(),
        String.valueOf(shown.classId()),
        shown.name(),
        assignment.opensAt(),
        open ? assignment.opensAt() : null,
        null,
        null,
        assignment.dueAt(),
        status,
        false,
        0,
        null,
        open && !completed && !examMissed && !shown.archived(),
        student.finishedAt(),
        null,
        completed && student.finishedAt().isAfter(assignment.dueAt()),
        null,
        null,
        null,
        null,
        null);
  }
}
