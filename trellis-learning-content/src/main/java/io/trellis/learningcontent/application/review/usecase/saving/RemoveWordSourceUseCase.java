package io.trellis.learningcontent.application.review.usecase.saving;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.CardSourceRepository;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Un-saves a word from one sentence. A card never answered and left with no sentence goes away; an
 * answered card stays with its history, so a slip of the finger never loses work.
 */
@Service
@RequiredArgsConstructor
public class RemoveWordSourceUseCase {
  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ReviewCardRepository cards;
  private final CardSourceRepository sources;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.word.unsave")
  public void execute(final RequestContext ctx, final String cardId, final String sourceId) {
    final VideoLearner learner = learners.resolve(ctx);
    final ReviewCard card = cardLoader.lockOwned(learner.id(), cardId);
    if (card.cardType() != CardType.WORD) {
      throw ReviewErrors.sourceNotFound(cardId, sourceId);
    }
    final long source = parseSource(cardId, sourceId);
    sources
        .findOwned(source, card.id(), learner.id())
        .orElseThrow(() -> ReviewErrors.sourceNotFound(cardId, sourceId));
    sources.delete(source);
    if (!card.isAnswered() && sources.countOfCard(card.id()) == 0) {
      cards.delete(card.id(), learner.id());
    }
  }

  private long parseSource(final String cardId, final String sourceId) {
    try {
      return EntityIds.parse(sourceId);
    } catch (IllegalArgumentException malformed) {
      throw ReviewErrors.sourceNotFound(cardId, sourceId);
    }
  }
}
