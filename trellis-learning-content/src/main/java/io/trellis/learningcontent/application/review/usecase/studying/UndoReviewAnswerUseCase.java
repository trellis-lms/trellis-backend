package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewCardMapper;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.port.ReviewLogRepository;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.model.ReviewLog;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Takes back the learner's newest answer: the card gets its schedule from before it, and the log
 * row is marked undone (never deleted), so today's counts skip it. Only the newest answer, once,
 * and only while its card has not moved since; anything else is {@code REVIEW_UNDO_REFUSED}.
 */
@Service
@RequiredArgsConstructor
public class UndoReviewAnswerUseCase {
  private final VideoLearners learners;
  private final ReviewCardRepository cards;
  private final ReviewLogRepository logs;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.answer.undo")
  public ReviewCardView execute(final RequestContext ctx, final String clientReviewId) {
    final VideoLearner learner = learners.resolve(ctx);
    final ReviewLog newest =
        logs.lockNewest(learner.id())
            .orElseThrow(() -> ReviewErrors.answerNotFound(clientReviewId));
    final ReviewLog target =
        logs.findByClientId(learner.id(), clientReviewId)
            .orElseThrow(() -> ReviewErrors.answerNotFound(clientReviewId));
    if (!target.id().equals(newest.id()) || target.isUndone()) {
      throw ReviewErrors.undoRefused(clientReviewId);
    }
    final ReviewCard card =
        cards
            .lockOwned(target.cardId(), learner.id())
            .orElseThrow(() -> ReviewErrors.undoRefused(clientReviewId));
    if (card.version() != target.versionAfter()) {
      throw ReviewErrors.undoRefused(clientReviewId);
    }

    final Instant now = DatabaseInstants.now(clock);
    final ReviewCard restored = card.rescheduled(target.scheduleBefore(), now);
    cards.update(restored);
    logs.markUndone(target.id(), now);
    return ReviewCardMapper.toQueueView(restored, now);
  }
}
