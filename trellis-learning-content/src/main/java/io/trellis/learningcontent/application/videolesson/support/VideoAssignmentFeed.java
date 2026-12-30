package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.assessment.api.AssignmentFeed;
import io.trellis.assessment.api.AssignmentItem;
import io.trellis.assessment.api.AssignmentPlace;
import io.trellis.assessment.api.dto.AssignmentGroup;
import io.trellis.assessment.api.dto.AssignmentKind;
import io.trellis.assessment.api.dto.AssignmentStatus;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.learningcontent.api.LearnerLessonCounts;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentToDoQueries;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRosters;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import io.trellis.learningcontent.domain.videolesson.value.QuizState;
import io.trellis.learningcontent.domain.videolesson.value.RosterStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
public class VideoAssignmentFeed implements AssignmentFeed, LearnerLessonCounts {
  private final VideoAssignmentRepository assignmentRepository;
  private final ClassRoster classRoster;
  private final LessonQuizzes quizzes;
  private final VideoAssignmentToDoQueries toDoQueries;
  private final Clock clock;

  @Override
  public AssignmentKind kind() {
    return AssignmentKind.VIDEO;
  }

  @Override
  // With the feature off the lessons cannot be opened, so the list goes without them.
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS, fallback = "noPlaces")
  public List<AssignmentPlace> placesOf(
      final Long studentId,
      final AssignmentGroup group,
      final AssignmentPlace after,
      final int limit) {
    return toDoQueries.places(scopeOf(studentId), group, after, limit);
  }

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS, fallback = "noCounts")
  public Map<AssignmentGroup, Long> countsOf(final Long studentId) {
    return toDoQueries.counts(scopeOf(studentId));
  }

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS, fallback = "noItems")
  public List<AssignmentItem> itemsOf(final Long studentId, final List<Long> ids) {
    final List<ClassMembership> memberships = classRoster.activeClassesOf(List.of(studentId));
    final List<VideoAssignment> assignments =
        assignmentRepository.ofIds(ids).stream()
            .filter(assignment -> !assignment.isCancelled())
            .toList();
    if (memberships.isEmpty() || assignments.isEmpty()) {
      return List.of();
    }
    final List<Long> classIds = memberships.stream().map(ClassMembership::classId).toList();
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

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS, fallback = "noneCompleted")
  public long completedBy(final Long studentId) {
    return toDoQueries.completedCount(scopeOf(studentId));
  }

  private VideoAssignmentToDoQueries.Scope scopeOf(final Long studentId) {
    final Map<Long, Instant> joinedAt =
        classRoster.activeClassesOf(List.of(studentId)).stream()
            .collect(Collectors.toMap(ClassMembership::classId, ClassMembership::joinedAt));
    final Set<Long> openClassIds =
        classRoster.classes(joinedAt.keySet()).values().stream()
            .filter(head -> !head.archived())
            .map(ClassHead::classId)
            .collect(Collectors.toSet());
    final Map<Long, QuizState> exams =
        quizzes.statesOf(toDoQueries.examsOfCompleted(studentId), studentId);

    return new VideoAssignmentToDoQueries.Scope(
        studentId,
        joinedAt,
        openClassIds,
        roundsIn(exams, QuizState.NONE, QuizState.HANDED_IN),
        roundsIn(exams, QuizState.MISSED),
        DatabaseInstants.now(clock));
  }

  private static Set<Long> roundsIn(final Map<Long, QuizState> exams, final QuizState... states) {
    final Set<QuizState> wanted = Set.of(states);
    return exams.entrySet().stream()
        .filter(exam -> wanted.contains(exam.getValue()))
        .map(Map.Entry::getKey)
        .collect(Collectors.toSet());
  }

  // With video study switched off the merged to-do list and home page carry the other work only.
  @SuppressWarnings("unused")
  private long noneCompleted(final Long studentId) {
    return 0L;
  }

  @SuppressWarnings("unused")
  private List<AssignmentPlace> noPlaces(
      final Long studentId,
      final AssignmentGroup group,
      final AssignmentPlace after,
      final int limit) {
    return List.of();
  }

  @SuppressWarnings("unused")
  private Map<AssignmentGroup, Long> noCounts(final Long studentId) {
    return Map.of();
  }

  @SuppressWarnings("unused")
  private List<AssignmentItem> noItems(final Long studentId, final List<Long> ids) {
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
