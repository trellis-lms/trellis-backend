package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.VideoAssignmentMapper;
import io.trellis.learningcontent.application.videolesson.mapper.VideoLessonMapper;
import io.trellis.learningcontent.application.videolesson.port.VideoAssignmentReminderRepository;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.AssignmentRoster;
import io.trellis.learningcontent.application.videolesson.support.RosterSheets;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentLoader;
import io.trellis.learningcontent.application.videolesson.support.VideoAssignmentViews;
import io.trellis.learningcontent.application.videolesson.view.VideoAssignmentDetailView;
import io.trellis.learningcontent.domain.videolesson.model.AssignedStudent;
import io.trellis.learningcontent.domain.videolesson.model.SentenceFigures;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.model.VideoLesson;
import io.trellis.learningcontent.domain.videolesson.policy.WeakSentences;
import io.trellis.learningcontent.domain.videolesson.value.LessonContent;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * One assignment as its teacher follows it: the pinned lesson, where the students stand in total
 * and how the class did on each key sentence.
 */
@Service
@RequiredArgsConstructor
public class GetVideoAssignmentUseCase {
  private final VideoAssignmentLoader assignments;
  private final VideoLessonRepository lessonRepository;
  private final AssignmentRoster roster;
  private final VideoAssignmentViews views;
  private final RosterSheets sheets;
  private final VideoAssignmentReminderRepository reminderRepository;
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

    final LessonContent content =
        lessonRepository.findRevision(lesson, assignment.lessonRevision()).orElseThrow();
    final List<AssignedStudent> roster = students.get(assignment.id());
    final List<SentenceFigures> figures =
        sheets.figuresOf(assignment, content.keyCueIndexes(), roster);

    return new VideoAssignmentDetailView(
        views.of(List.of(assignment), students).getFirst(),
        VideoLessonMapper.toLessonContentView(content),
        VideoAssignmentMapper.toRosterCountsView(
            roster, !assignment.isCancelled() && !assignment.opensAt().isAfter(now)),
        figures.stream().map(VideoAssignmentMapper::toSentenceFiguresView).toList(),
        WeakSentences.of(figures),
        reminderRepository.of(assignment.id()).stream()
            .map(VideoAssignmentMapper::toAssignmentReminderView)
            .toList());
  }
}
