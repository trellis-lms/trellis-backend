package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassHead;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.api.UserDisplayNames;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.view.RosterStudentView;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentDetailView;
import io.trellis.learningcontent.domain.review.policy.SearchText;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** One assignment as its teacher follows it: the pinned lesson and where each student stands. */
@Service
@RequiredArgsConstructor
public class GetVideoAssignmentUseCase {
  private final VideoAssignmentLoader assignments;
  private final VideoLessonRepository lessonRepository;
  private final AssignmentRoster roster;
  private final VideoAssignmentViews views;
  private final ClassRoster classRoster;
  private final UserDisplayNames displayNames;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.get")
  public VideoAssignmentDetailView execute(final RequestContext ctx, final String id) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    final Instant now = DatabaseInstants.now(clock);
    final Map<Long, List<AssignedStudent>> students = roster.studentsOf(List.of(assignment), now);
    final VideoLesson lesson = lessonRepository.findById(assignment.lessonId()).orElseThrow();

    return new VideoAssignmentDetailView(
        views.of(List.of(assignment), students).getFirst(),
        VideoLessonMapper.toLessonContentView(
            lessonRepository.findRevision(lesson, assignment.lessonRevision()).orElseThrow()),
        rows(assignment, students.get(assignment.id())));
  }

  private List<RosterStudentView> rows(
      final VideoAssignment assignment, final List<AssignedStudent> students) {
    final Map<Long, String> names =
        displayNames.namesOf(students.stream().map(AssignedStudent::studentId).toList());
    final Map<Long, ClassHead> heads = classRoster.classes(assignment.classIds());
    // Those to chase first, then by name; former members after everyone.
    final Comparator<AssignedStudent> order =
        Comparator.comparing(AssignedStudent::formerMember)
            .thenComparing(AssignedStudent::status)
            .thenComparing(student -> SearchText.of(names.getOrDefault(student.studentId(), "")))
            .thenComparing(AssignedStudent::studentId);
    return students.stream()
        .sorted(order)
        .map(
            student ->
                VideoAssignmentMapper.toRosterStudentView(
                    student,
                    names.get(student.studentId()),
                    student.classId() == null ? null : heads.get(student.classId()).name()))
        .toList();
  }
}
