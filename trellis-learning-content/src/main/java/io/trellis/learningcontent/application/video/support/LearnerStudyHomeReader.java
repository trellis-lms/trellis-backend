package io.trellis.learningcontent.application.video.support;

import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.HomeReview;
import io.trellis.learningcontent.api.HomeStreak;
import io.trellis.learningcontent.api.HomeStudyTime;
import io.trellis.learningcontent.api.HomeVideo;
import io.trellis.learningcontent.api.HomeVideos;
import io.trellis.learningcontent.api.LearnerStudyHome;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.application.review.port.ReviewQueries;
import io.trellis.learningcontent.application.review.support.ReviewDecks;
import io.trellis.learningcontent.application.review.support.TodayQueue;
import io.trellis.learningcontent.application.review.view.ReviewCardTotalsView;
import io.trellis.learningcontent.application.video.mapper.VideoLibraryMapper;
import io.trellis.learningcontent.application.video.port.VideoLibraryQueries;
import io.trellis.learningcontent.application.video.port.VideoStudyTimeRepository;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.ReviewQueuePlan;
import io.trellis.learningcontent.domain.review.policy.Streak;
import io.trellis.learningcontent.domain.review.policy.StudyMinutes;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Each block from the same reads its own screen uses: the review queue, the streak of the review
 * home and the video library. A first visit creates the learner row, so a caller needs a
 * transaction that writes.
 */
@Service
@RequiredArgsConstructor
public class LearnerStudyHomeReader implements LearnerStudyHome {
  private final VideoLearners learners;
  private final TodayQueue todayQueue;
  private final ReviewQueries reviewQueries;
  private final VideoLibraryQueries libraryQueries;
  private final VideoStudyTimeRepository studyTime;
  private final Clock clock;

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  public HomeReview reviewOf(final RequestContext ctx, final int limit) {
    final VideoLearner learner = learners.resolve(ctx);
    final TodayQueue.Cards today =
        todayQueue.of(
            learner, ReviewDecks.filterOf(null, null, null), DatabaseInstants.now(clock), false);
    final List<ReviewCard> due = new ArrayList<>(today.learning());
    due.addAll(today.reviews());
    final ReviewCardTotalsView totals = reviewQueries.totals(learner.id());

    return new HomeReview(
        today.size(),
        (long) totals.young() + totals.mature(),
        ReviewQueuePlan.mix(due, today.fresh()).stream()
            .limit(limit)
            .map(VideoLibraryMapper::toHomeDueCard)
            .toList());
  }

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  public HomeStreak streakOf(final RequestContext ctx) {
    final VideoLearner learner = learners.resolve(ctx);
    final LocalDate today = todayOf(learner, DatabaseInstants.now(clock));
    final Set<LocalDate> studyDays =
        reviewQueries.studyDays(learner.id(), Streak.oldestDayCounted(today), today);

    return new HomeStreak(Streak.of(studyDays, today), studyDays.contains(today));
  }

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  public HomeVideos videosOf(final RequestContext ctx, final int recentLimit) {
    final List<HomeVideo> videos =
        libraryQueries
            .pageRecent(learners.resolve(ctx).id(), null, recentLimit + 1)
            .items()
            .stream()
            .map(VideoLibraryMapper::toHomeVideo)
            .toList();

    return videos.isEmpty()
        ? new HomeVideos(null, List.of())
        : new HomeVideos(videos.getFirst(), videos.subList(1, videos.size()));
  }

  @Override
  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  public HomeStudyTime studyTimeOf(final RequestContext ctx) {
    final VideoLearner learner = learners.resolve(ctx);
    final LocalDate today = todayOf(learner, DatabaseInstants.now(clock));
    final long studied =
        studyTime.watchedMsOn(learner.id(), today)
            + reviewQueries.answersByDay(learner.id(), today, today).stream()
                .mapToLong(ReviewQueries.DayAnswers::durationMs)
                .sum();

    return new HomeStudyTime(
        studied == 0 ? 0 : StudyMinutes.spent(studied), learner.dailyGoalMinutes());
  }

  private static LocalDate todayOf(final VideoLearner learner, final Instant now) {
    return StudyDay.of(now, ZoneId.of(learner.timeZone()));
  }
}
