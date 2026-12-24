package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassRoster;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentRosters;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The students of many assignments at once: one query for members and one for progress. */
@Service
@RequiredArgsConstructor
public class AssignmentRoster {
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;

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

    return assignments.stream()
        .collect(
            Collectors.toMap(
                VideoAssignment::id,
                assignment ->
                    AssignmentRosters.of(
                        assignment,
                        members,
                        progress.getOrDefault(assignment.id(), List.of()),
                        now)));
  }
}
