package io.trellis.learningcontent.application.videolesson.usecase.reviewing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.classroom.api.ClassMembership;
import io.trellis.classroom.api.ClassRoster;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoLessonPermissions;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.videolesson.mapper.ClassCardMapper;
import io.trellis.learningcontent.application.videolesson.port.ClassCardQueries;
import io.trellis.learningcontent.application.videolesson.support.OwnedClasses;
import io.trellis.learningcontent.application.videolesson.view.ClassCardFiguresView;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.videolesson.policy.ClassCardRules;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How one of the caller's classes is doing with the flashcards of its video lessons: totals over
 * the students who are members now. Personal cards never enter, and no student is named or counted
 * out.
 */
@Service
@RequiredArgsConstructor
public class GetClassCardFiguresUseCase {
  private final OwnedClasses ownedClasses;
  private final ClassRoster classRoster;
  private final ClassCardQueries classCardQueries;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoLessonPermissions.READ)
  @Transactional(readOnly = true)
  @Observed(name = "video-assignment.card-figures-of-class")
  public ClassCardFiguresView execute(final RequestContext ctx, final String classId) {
    final long id = ownedClasses.requireOwned(ctx, classId);
    final List<Long> studentIds =
        classRoster.activeMembersOf(List.of(id)).stream().map(ClassMembership::studentId).toList();

    final Instant now = DatabaseInstants.now(clock);
    final Instant activeSince = now.minus(Duration.ofDays(ClassCardRules.ACTIVE_DAYS));
    final ClassCardQueries.Totals totals =
        classCardQueries.totals(id, studentIds, now, activeSince, ReviewLimits.RETENTION_DAYS);

    return ClassCardMapper.toClassCardFiguresView(totals);
  }
}
