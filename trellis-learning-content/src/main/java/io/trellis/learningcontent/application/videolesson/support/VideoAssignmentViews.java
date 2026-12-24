package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.assessment.api.RoundHead;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentHeading;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentRepository;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** The summaries of many assignments, with a fixed number of queries. */
@Service
@RequiredArgsConstructor
public class VideoAssignmentViews {
  private final ClassRoster classRoster;
  private final VideoAssignmentRepository assignmentRepository;
  private final AssignmentRoster roster;
  private final LessonQuizzes quizzes;

  public List<VideoAssignmentView> of(final List<VideoAssignment> assignments, final Instant now) {
    return of(assignments, roster.studentsOf(assignments, now));
  }

  public List<VideoAssignmentView> of(
      final List<VideoAssignment> assignments, final Map<Long, List<AssignedStudent>> students) {
    final Map<Long, ClassHead> heads =
        classRoster.classes(
            assignments.stream()
                .flatMap(assignment -> assignment.classIds().stream())
                .distinct()
                .toList());
    final Map<Long, VideoAssignmentHeading> headings =
        assignmentRepository.headingsOf(assignments.stream().map(VideoAssignment::id).toList());
    final Map<Long, RoundHead> exams = quizzes.headsOf(assignments);
    return assignments.stream()
        .map(
            assignment ->
                VideoAssignmentMapper.toVideoAssignmentView(
                    assignment,
                    headings.get(assignment.id()),
                    heads,
                    AssignmentFigures.of(students.get(assignment.id())),
                    assignment.quizRoundId() == null ? null : exams.get(assignment.quizRoundId())))
        .toList();
  }
}
