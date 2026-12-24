package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.review.support.ReviewDecks;
import io.trellis.learningcontent.application.review.support.TodayQueue;
import io.trellis.learningcontent.application.review.view.ReviewQueueView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.review.policy.ReviewQueuePlan;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Today's queue of the signed-in learner, the web mock's {@code dayQueue}:
 *
 * <ol>
 *   <li>learning and relearning cards due within the learn-ahead window;
 *   <li>review cards due before the next study day, most overdue first, up to the reviews left;
 *   <li>new sentence cards, up to the smaller of the new cards left and the sentences left;
 *   <li>new words for the rest of the new cards left.
 * </ol>
 *
 * One new card goes after every four due ones. Suspended and buried cards never come. The batch
 * carries each card's four previews, computed now, so the buttons show what the server will do.
 */
@Service
@RequiredArgsConstructor
public class GetReviewQueueUseCase {
  private final VideoLearners learners;
  private final TodayQueue todayQueue;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.queue.get")
  public ReviewQueueView execute(final RequestContext ctx, final ReviewQueueQuery query) {
    final CardFilter filter = ReviewDecks.filterOf(query.deck(), query.topic(), query.language());
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final TodayQueue.Cards today = todayQueue.of(learner, filter, now, query.extraNew());

    final List<ReviewCard> due = new ArrayList<>(today.learning());
    due.addAll(today.reviews());
    final List<ReviewCard> queue = ReviewQueuePlan.mix(due, today.fresh());

    return new ReviewQueueView(
        queue.stream()
            .limit(ReviewLimits.BATCH_SIZE)
            .map(card -> ReviewCardMapper.toQueueView(card, now))
            .toList(),
        new ReviewQueueView.QueueCountsView(
            today.fresh().size(), today.learning().size(), today.reviews().size()),
        new ReviewQueueView.QueueLeftView(
            today.newLeft(), today.sentencesLeft(), today.reviewsLeft()),
        today.studyDay());
  }
}
