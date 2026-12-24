package io.trellis.learningcontent.application.videolesson.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentWorkRepository;
import io.trellis.learningcontent.application.videolesson.support.MyVideoAssignments;
import io.trellis.learningcontent.application.videolesson.view.LessonContentView;
import io.trellis.learningcontent.application.videolesson.view.MyVideoAssignmentView;
import io.trellis.learningcontent.domain.videolesson.model.AssignmentProgress;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The student's page of an assigned lesson. Before the opening time it names the steps, the number
 * of sentences and the words; the video and its captions come with the opening.
 */
@Service
@RequiredArgsConstructor
public class GetMyVideoAssignmentUseCase {
  private final MyVideoAssignments assignments;
  private final VideoAssignmentWorkRepository workRepository;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-assignment.mine")
  public MyVideoAssignmentView execute(final RequestContext ctx, final String id) {
    final MyVideoAssignments.Mine mine = assignments.require(ctx, id);
    final VideoAssignment assignment = mine.assignment();
    final Instant now = DatabaseInstants.now(clock);
    final boolean open = !assignment.opensAt().isAfter(now);
    final LessonContent content = assignments.contentOf(assignment);
    final LessonContentView contentView = VideoLessonMapper.toLessonContentView(content);

    return new MyVideoAssignmentView(
        String.valueOf(assignment.id()),
        content.title(),
        mine.className(),
        assignment.opensAt(),
        assignment.dueAt(),
        assignment.steps(),
        open,
        content.keySentenceCount(),
        contentView.words(),
        open ? contentView : null,
        VideoAssignmentMapper.toMyLessonProgressView(
            workRepository.sentencesOf(assignment.id(), mine.studentId()),
            workRepository
                .find(assignment.id(), mine.studentId())
                .map(AssignmentProgress::completedAt)
                .orElse(null),
            assignment.dueAt()));
  }
}
