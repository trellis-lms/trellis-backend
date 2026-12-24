package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.CardFilter;
import io.trellis.learningcontent.application.review.port.DayCounts;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.application.review.support.ReviewDecks;
import io.trellis.learningcontent.application.review.view.ReviewQueueView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.review.policy.ReviewQueuePlan;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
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
  private final ReviewCardRepository cards;
  private final ReviewLogRepository logs;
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
    final ZoneId zone = ZoneId.of(learner.timeZone());
    final LocalDate studyDay = StudyDay.of(now, zone);
    final DayCounts done = logs.countsOn(learner.id(), studyDay);

    final int reviewsLeft = Math.max(0, ReviewLimits.REVIEWS_PER_DAY - done.reviewsDone());
    final int newLeft =
        query.extraNew()
            ? ReviewLimits.EXTRA_NEW
            : Math.max(0, ReviewLimits.NEW_PER_DAY - done.newDone());
    final int sentencesLeft =
        query.extraNew()
            ? ReviewLimits.EXTRA_NEW
            : Math.max(0, learner.sentenceCardsPerDay() - done.newSentencesDone());

    final List<ReviewCard> learning =
        cards.learningDue(
            learner.id(),
            now,
            now.plus(ReviewLimits.LEARN_AHEAD),
            filter,
            ReviewLimits.LEARNING_READ_MAX);
    final List<ReviewCard> reviews =
        reviewsLeft == 0
            ? List.of()
            : cards.reviewsDue(
                learner.id(), now, StudyDay.nextStart(now, zone), filter, reviewsLeft);
    final int sentenceCap = Math.min(newLeft, sentencesLeft);
    final List<ReviewCard> sentences =
        sentenceCap == 0
            ? List.of()
            : cards.newCards(learner.id(), CardType.SENTENCE, now, filter, sentenceCap);
    final int wordCap = newLeft - sentences.size();
    final List<ReviewCard> words =
        wordCap == 0
            ? List.of()
            : cards.newCards(learner.id(), CardType.WORD, now, filter, wordCap);

    final List<ReviewCard> due = new ArrayList<>(learning);
    due.addAll(reviews);
    final List<ReviewCard> fresh = new ArrayList<>(sentences);
    fresh.addAll(words);
    fresh.sort(Comparator.comparing(ReviewCard::createdAt).thenComparing(ReviewCard::id));
    final List<ReviewCard> queue = ReviewQueuePlan.mix(due, fresh);

    return new ReviewQueueView(
        queue.stream()
            .limit(ReviewLimits.BATCH_SIZE)
            .map(card -> ReviewCardMapper.toQueueView(card, now))
            .toList(),
        new ReviewQueueView.QueueCountsView(fresh.size(), learning.size(), reviews.size()),
        new ReviewQueueView.QueueLeftView(newLeft, sentencesLeft, reviewsLeft),
        studyDay);
  }
}
