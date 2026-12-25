package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassRoster;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRosters;
import io.trellis.learningcontent.domain.videolesson.value.QuizStanding;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The students of many assignments at once: one query for members, one for progress and one call
 * for their exams.
 */
@Service
@RequiredArgsConstructor
public class AssignmentRoster {
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;
  private final LessonQuizzes quizzes;

  public Map<Long, List<AssignedStudent>> studentsOf(
      final Collection<VideoAssignment> assignments, final Instant now) {
    final List<AssignmentRosters.Member> members =
        classRoster
            .activeMembersOf(
                assignments.stream()
                    .flatMap(assignment -> assignment.classIds().stream())
                    .distinct()
                    .toList())
            .stream()
            .map(
                member ->
                    new AssignmentRosters.Member(
                        member.classId(), member.studentId(), member.joinedAt()))
            .toList();
    final Map<Long, List<AssignmentProgress>> progress =
        assignmentRepository
            .progressOf(assignments.stream().map(VideoAssignment::id).toList())
            .stream()
            .collect(Collectors.groupingBy(AssignmentProgress::assignmentId));

    final Map<Long, Map<Long, QuizStanding>> standings =
        quizzes.standingsOf(
            assignments,
            Stream.concat(
                    members.stream().map(AssignmentRosters.Member::studentId),
                    progress.values().stream()
                        .flatMap(List::stream)
                        .map(AssignmentProgress::studentId))
                .distinct()
                .toList());

    return assignments.stream()
        .collect(
            Collectors.toMap(
                VideoAssignment::id,
                assignment ->
                    AssignmentRosters.of(
                        assignment,
                        members,
                        progress.getOrDefault(assignment.id(), List.of()),
                        standings.getOrDefault(assignment.id(), Map.of()),
                        now)));
  }
}
