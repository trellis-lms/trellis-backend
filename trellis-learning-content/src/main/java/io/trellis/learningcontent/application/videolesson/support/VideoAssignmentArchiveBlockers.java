package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.classroom.api.ClassArchiveBlocker;
import io.trellis.classroom.api.ClassArchiveBlockers;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * A class cannot be archived while a video lesson given to it has its due date ahead and one of its
 * students has not finished.
 */
@Service
@RequiredArgsConstructor
public class VideoAssignmentArchiveBlockers implements ClassArchiveBlockers {
  static final String KIND = "VIDEO_ASSIGNMENT";

  private final VideoAssignmentRepository assignmentRepository;
  private final ClassRoster classRoster;
  private final AssignmentRoster roster;
  private final Clock clock;

  @Override
  public List<ClassArchiveBlocker> blockersOf(final Long classId) {
    final Instant now = DatabaseInstants.now(clock);
    final List<VideoAssignment> live =
        assignmentRepository.ofClass(classId).stream()
            .filter(assignment -> assignment.isLive(now))
            .toList();
    if (live.isEmpty()) {
      return List.of();
    }
    final Set<Long> students =
        classRoster.activeMembersOf(List.of(classId)).stream()
            .map(ClassMembership::studentId)
            .collect(Collectors.toSet());
    final List<Long> ids = live.stream().map(VideoAssignment::id).toList();
    final Map<Long, Set<Long>> finished =
        roster.studentsOf(live, now).entrySet().stream()
            .collect(
                Collectors.toMap(
                    Map.Entry::getKey,
                    entry ->
                        entry.getValue().stream()
                            .filter(student -> student.status().isFinished())
                            .map(AssignedStudent::studentId)
                            .collect(Collectors.toSet())));
    final Map<Long, VideoAssignmentHeading> headings = assignmentRepository.headingsOf(ids);
    return live.stream()
        .filter(
            assignment -> !finished.getOrDefault(assignment.id(), Set.of()).containsAll(students))
        .map(
            assignment ->
                new ClassArchiveBlocker(
                    KIND, headings.get(assignment.id()).title(), assignment.id().toString()))
        .toList();
  }
}
