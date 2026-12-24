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
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import io.trellis.learningcontent.domain.video.value.StudyDay;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * One action on several cards, as the web mock's: suspend keeps the FSRS state, resume brings it
 * back, bury hides the card until the next study day, reset makes it new again, delete removes the
 * card and its sentences but keeps its answers. Cards that are gone or another learner's are
 * skipped.
 */
@Service
@RequiredArgsConstructor
public class ApplyCardActionUseCase {
  private final VideoLearners learners;
  private final ReviewCardRepository cards;
  private final ValidationPipeline<ApplyCardActionCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.cards.action")
  public CardsChangedView execute(final RequestContext ctx, final ApplyCardActionCommand command) {
    validationPipeline.validate(ctx, command);
    final VideoLearner learner = learners.resolve(ctx);
    final Instant now = DatabaseInstants.now(clock);
    final Instant nextDay = StudyDay.nextStart(now, ZoneId.of(learner.timeZone()));
    int changed = 0;
    for (final ReviewCard card :
        cards.lockOwnedAll(OwnedCardIds.parse(command.cardIds()), learner.id())) {
      switch (command.action()) {
        case SUSPEND -> {
          if (!card.isSuspended()) {
            cards.update(card.withSuspension(now, now));
            changed++;
          }
        }
        case RESUME -> {
          if (card.isSuspended()) {
            cards.update(card.withSuspension(null, now));
            changed++;
          }
        }
        case BURY -> {
          cards.update(card.buried(nextDay, now));
          changed++;
        }
        case RESET -> {
          cards.update(card.reset(now));
          changed++;
        }
        case DELETE -> {
          cards.delete(card.id(), learner.id());
          changed++;
        }
      }
    }
    return new CardsChangedView(changed);
  }
}
