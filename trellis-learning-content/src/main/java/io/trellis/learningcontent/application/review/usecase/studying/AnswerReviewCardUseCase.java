package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.review.view.ReviewAnswerView;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.review.fsrs.FsrsParameters;
import io.trellis.learningcontent.domain.review.fsrs.FsrsScheduler;
import io.trellis.learningcontent.domain.review.model.CardSchedule;
import io.trellis.learningcontent.domain.review.model.Rating;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import io.trellis.learningcontent.domain.review.policy.ReviewLimits;
import io.trellis.learningcontent.domain.review.policy.SentenceRatings;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.PracticeOutcome;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores one answer and reschedules the card with FSRS on the server, in one transaction. The
 * client's own schedule is never read. The card is locked first, so answers of one card queue
 * behind each other: a retried answer (same {@code clientReviewId}) then finds the stored one and
 * replays it, and a second device that saw the same version gets {@code REVIEW_CARD_CHANGED}.
 */
@Service
@RequiredArgsConstructor
public class AnswerReviewCardUseCase {
  private static final int ELAPSED_DECIMALS = 2;
  private static final String FIELD_RATING = "rating";
  private static final BigDecimal SECONDS_PER_DAY =
      BigDecimal.valueOf(Duration.ofDays(1).toSeconds());

  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ReviewCardRepository cards;
  private final ReviewLogRepository logs;
  private final PracticeAnswerRepository practiceAnswers;
  private final ValidationPipeline<AnswerReviewCardCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.answer.record")
  public ReviewAnswerView execute(final RequestContext ctx, final AnswerReviewCardCommand command) {
    validationPipeline.validate(ctx, command);
    final VideoLearner learner = learners.resolve(ctx);

    final Optional<ReviewAnswerView> replay = replayOf(learner.id(), command);
    if (replay.isPresent()) {
      return replay.get();
    }

    final ReviewCard card = cardLoader.lockOwned(learner.id(), command.cardId());
    // A retry that was waiting on the lock finds the first attempt committed now.
    final Optional<ReviewAnswerView> replayAfterLock = replayOf(learner.id(), command);
    if (replayAfterLock.isPresent()) {
      return replayAfterLock.get();
    }
    if (card.isSuspended()) {
      throw ReviewErrors.cardSuspended(card.id(), card.version());
    }
    if (card.version() != command.expectedVersion()) {
      throw ReviewErrors.cardChanged(card.id(), card.version(), command.expectedVersion());
    }

    final CardSchedule before = card.schedule();
    checkSentenceRating(learner.id(), card, before, command.rating());

    final Instant now = DatabaseInstants.now(clock);
    final CardSchedule after = FsrsScheduler.review(before, command.rating(), now);
    final ReviewCard next = card.rescheduled(after, now);

    final ReviewLog draft =
        new ReviewLog(
            null,
            learner.id(),
            card.id(),
            command.clientReviewId(),
            card.cardType(),
            card.surface(),
            command.rating(),
            before.state(),
            after.state(),
            now,
            learner.studyDayAt(now),
            elapsedDays(before, now),
            after.scheduledDays(),
            after.dueAt(),
            durationOf(command),
            FsrsParameters.ALGORITHM_VERSION,
            before,
            next.version(),
            null);
    final Optional<ReviewLog> stored = logs.appendIfAbsent(draft);
    if (stored.isEmpty()) {
      // Lost a race on the client id to another card's answer: it is that answer's id now.
      return replayOf(learner.id(), command)
          .orElseThrow(() -> ReviewErrors.answerIdReused(command.clientReviewId()));
    }
    cards.update(next);

    return new ReviewAnswerView(ReviewCardMapper.toQueueView(next, now), answerView(stored.get()));
  }

  /**
   * The stored answer of this client id: the same card and rating replay it with the card as it is
   * now; anything else means the id was reused.
   */
  private Optional<ReviewAnswerView> replayOf(
      final long learnerId, final AnswerReviewCardCommand command) {
    final Optional<ReviewLog> found = logs.findByClientId(learnerId, command.clientReviewId());
    if (found.isEmpty()) {
      return Optional.empty();
    }
    final ReviewLog log = found.get();
    final long cardId = cardLoader.parse(command.cardId());
    if (log.cardId() != cardId || log.rating() != command.rating()) {
      throw ReviewErrors.answerIdReused(command.clientReviewId());
    }
    final ReviewCard current =
        cards
            .findOwned(cardId, learnerId)
            .orElseThrow(() -> ReviewErrors.cardNotFound(command.cardId()));
    return Optional.of(
        new ReviewAnswerView(
            ReviewCardMapper.toQueueView(current, DatabaseInstants.now(clock)), answerView(log)));
  }

  /**
   * A sentence card's exercise was graded by the server; since the card was last rated, its newest
   * outcome bounds the rating. A card rated without an exercise (given up) is left to the learner.
   */
  private void checkSentenceRating(
      final long learnerId, final ReviewCard card, final CardSchedule before, final Rating rating) {
    if (card.sentence() == null) {
      return;
    }
    final Instant since =
        before.lastReviewedAt() == null ? card.createdAt() : before.lastReviewedAt();
    final Optional<PracticeOutcome> outcome =
        practiceAnswers.newestOutcomeForCard(learnerId, card.id(), since);
    final Violations violations = new Violations();
    violations.check(
        outcome.map(graded -> SentenceRatings.allows(graded, rating)).orElse(true),
        FIELD_RATING,
        VideoValidationCodes.NOT_ALLOWED,
        "the rating does not match how the sentence exercise went");
    violations.throwIfAny();
  }

  private static ReviewAnswerView.AnswerView answerView(final ReviewLog log) {
    return new ReviewAnswerView.AnswerView(
        log.clientReviewId(), log.rating(), log.reviewedAt(), log.dueAfter(), log.scheduledDays());
  }

  private static int durationOf(final AnswerReviewCardCommand command) {
    if (command.durationMs() == null) {
      return 0;
    }
    return Math.min(command.durationMs(), ReviewLimits.MAX_DURATION_MS);
  }

  private static BigDecimal elapsedDays(final CardSchedule before, final Instant now) {
    if (before.lastReviewedAt() == null || before.lastReviewedAt().isAfter(now)) {
      return BigDecimal.ZERO.setScale(ELAPSED_DECIMALS);
    }
    final long seconds = Duration.between(before.lastReviewedAt(), now).toSeconds();
    return BigDecimal.valueOf(seconds)
        .divide(SECONDS_PER_DAY, ELAPSED_DECIMALS, RoundingMode.HALF_UP);
  }
}
