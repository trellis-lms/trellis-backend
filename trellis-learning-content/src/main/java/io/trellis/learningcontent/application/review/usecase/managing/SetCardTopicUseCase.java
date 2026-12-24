package io.trellis.learningcontent.application.review.usecase.managing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.OwnedCardIds;
import io.trellis.learningcontent.application.review.view.CardsChangedView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.CardType;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts some of the learner's words in a topic, or in none. It is the learner's choice from then on:
 * automatic sorting never changes it. Sentence cards have no topic and are skipped.
 */
@Service
@RequiredArgsConstructor
public class SetCardTopicUseCase {
  private final VideoLearners learners;
  private final ReviewCardRepository cards;
  private final ValidationPipeline<SetCardTopicCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.cards.topic")
  public CardsChangedView execute(final RequestContext ctx, final SetCardTopicCommand command) {
    validationPipeline.validate(ctx, command);
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    int changed = 0;
    for (final ReviewCard card :
        cards.lockOwnedAll(OwnedCardIds.parse(command.cardIds()), learner.id())) {
      if (card.cardType() == CardType.WORD) {
        cards.update(card.withLearnerTopic(command.topic(), now));
        changed++;
      }
    }
    return new CardsChangedView(changed);
  }
}
