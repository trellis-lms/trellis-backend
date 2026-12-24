package io.trellis.learningcontent.application.review.usecase.overview;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.support.ReviewDecks;
import io.trellis.learningcontent.application.review.support.TodayQueue;
import io.trellis.learningcontent.application.review.view.ReviewProgressView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.review.policy.Streak;
import io.trellis.learningcontent.domain.review.policy.StudyMinutes;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The streak, the 30-day retention and today's minutes. All three are read from the answers, so an
 * undo and a second device show at once.
 */
@Service
@RequiredArgsConstructor
public class GetReviewProgressUseCase {
  private final VideoLearners learners;
  private final ReviewQueries queries;
  private final TodayQueue todayQueue;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.progress.get")
  public ReviewProgressView execute(final RequestContext ctx) {
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final LocalDate today = StudyDay.of(now, ZoneId.of(learner.timeZone()));

    final Set<LocalDate> studyDays =
        queries.studyDays(learner.id(), Streak.oldestDayCounted(today), today);

    final ReviewQueries.RetentionCounts retention =
        queries.retention(learner.id(), today.minusDays(ReviewLimits.RETENTION_DAYS - 1L), today);

    final int queued =
        todayQueue.of(learner, ReviewDecks.filterOf(null, null, null), now, false).size();
    final Double median = queries.medianAnswerMs(learner.id(), ReviewLimits.MEDIAN_ANSWERS_READ);

    return new ReviewProgressView(
        Streak.of(studyDays, today),
        studyDays.contains(today),
        retention.answers() == 0 ? null : (double) retention.known() / retention.answers(),
        StudyMinutes.expected(queued, median));
  }
}
