package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.application.videolesson.support.MyVideoAssignments;
import io.trellis.learningcontent.application.videolesson.support.RosterSheets;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.view.AssignmentStudentView;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** One student of the caller's assignment. The typed text of a dictation is not shown. */
@Service
@RequiredArgsConstructor
public class GetAssignmentStudentUseCase {
  private final VideoAssignmentLoader assignments;
  private final MyVideoAssignments lessons;
  private final AssignmentRoster roster;
  private final RosterSheets sheets;
  private final VideoAssignmentWorkRepository workRepository;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.student")
  public AssignmentStudentView execute(
      final RequestContext ctx, final String id, final String studentId) {
    final VideoAssignment assignment = assignments.requireOwned(ctx, id);
    final AssignedStudent student =
        roster
            .studentsOf(List.of(assignment), DatabaseInstants.now(clock))
            .get(assignment.id())
            .stream()
            .filter(row -> String.valueOf(row.studentId()).equals(studentId))
            .findFirst()
            .orElseThrow(() -> VideoLessonErrors.studentNotFound(studentId));

    return new AssignmentStudentView(
        sheets
            .rows(assignment, lessons.contentOf(assignment).keyCueIndexes(), List.of(student))
            .getFirst(),
        workRepository.savedWordsOf(assignment.id(), student.studentId()).size(),
        workRepository.sentencesOf(assignment.id(), student.studentId()).stream()
            .map(VideoAssignmentMapper::toSentenceProgressView)
            .toList());
  }
}
