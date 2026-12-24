package io.trellis.learningcontent.application.videolesson.usecase.authoring;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.port.VideoLessonRepository;
import io.trellis.learningcontent.application.videolesson.support.LessonOverviews;
import io.trellis.learningcontent.application.videolesson.support.LessonOwners;
import io.trellis.learningcontent.application.videolesson.view.VideoLessonTotalsView;
import io.trellis.learningcontent.domain.videolesson.model.VideoAssignment;
import io.trellis.learningcontent.domain.videolesson.policy.AssignmentFigures;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetVideoLessonTotalsUseCase {
  private final VideoLessonRepository lessonRepository;
  private final LessonOverviews overviews;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  @Observed(name = "video-lesson.totals")
  public VideoLessonTotalsView execute(final RequestContext ctx) {
    final long ownerId = LessonOwners.ownerId(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final Map<String, Integer> languages = lessonRepository.countByLanguage(ownerId);
    final LessonOverviews.Given given = overviews.givenBy(ownerId, now);
    final AssignmentFigures figures =
        given.rosters().values().stream()
            .map(AssignmentFigures::of)
            .reduce(AssignmentFigures.NONE, AssignmentFigures::plus);

    return new VideoLessonTotalsView(
        languages.values().stream().mapToInt(Integer::intValue).sum(),
        // A lesson with an assignment is always saved.
        (int)
            given.assignments().stream()
                .filter(assignment -> assignment.isLive(now))
                .map(VideoAssignment::lessonId)
                .distinct()
                .count(),
        figures.completionRate(),
        figures.overdue(),
        List.copyOf(languages.keySet()));
  }
}
