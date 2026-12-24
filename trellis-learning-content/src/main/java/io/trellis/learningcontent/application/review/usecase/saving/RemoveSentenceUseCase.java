package io.trellis.learningcontent.application.review.usecase.saving;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.video.port.PracticeAnswerRepository;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.review.policy.SentenceCardRule;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Un-saves a sentence card. Only a card never answered goes; an answered one stays with its history
 * and the call answers {@code REVIEW_SENTENCE_KEPT}, as does one the next practice answer would
 * make again (the newest answer missed, or the two newest shaky).
 */
@Service
@RequiredArgsConstructor
public class RemoveSentenceUseCase {
  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ReviewCardRepository cards;
  private final PracticeAnswerRepository practiceAnswers;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.sentence.unsave")
  public void execute(final RequestContext ctx, final String cardId) {
    final VideoLearner learner = learners.resolve(ctx);
    final ReviewCard card = cardLoader.lockOwned(learner.id(), cardId);
    if (card.cardType() != CardType.SENTENCE) {
      throw ReviewErrors.cardNotFound(cardId);
    }
    if (card.isAnswered() || practiceWouldRemake(learner, card)) {
      throw ReviewErrors.sentenceKept(cardId);
    }
    cards.delete(card.id(), learner.id());
  }

  /** Removing a card the next answer would make again only confuses the learner. */
  private boolean practiceWouldRemake(final VideoLearner learner, final ReviewCard card) {
    if (!learner.sentenceCardsAutomatic()) {
      return false;
    }
    return SentenceCardRule.needsCard(
        practiceAnswers.newestOutcomes(
            learner.id(),
            card.sentence().videoId().value(),
            card.cardKey(),
            SentenceCardRule.ANSWERS_READ));
  }
}
