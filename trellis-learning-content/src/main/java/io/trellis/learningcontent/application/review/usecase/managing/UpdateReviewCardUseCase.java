package io.trellis.learningcontent.application.review.usecase.managing;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.port.ReviewCardRepository;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.review.support.ReviewCardViews;
import io.trellis.learningcontent.application.review.view.ReviewCardView;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves the learner's meaning and note of a card against the version they read ({@code If-Match});
 * an answer or edit made meanwhile answers 412. The schedule is kept.
 */
@Service
@RequiredArgsConstructor
public class UpdateReviewCardUseCase {
  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ReviewCardRepository cards;
  private final ReviewCardViews views;
  private final ValidationPipeline<UpdateReviewCardCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.card.update")
  public ReviewCardView execute(
      final RequestContext ctx,
      final String id,
      final long expectedVersion,
      final UpdateReviewCardCommand command) {
    validationPipeline.validate(ctx, command);
    final VideoLearner learner = learners.resolve(ctx);
    final ReviewCard card = cardLoader.lockOwned(learner.id(), id);
    if (card.version() != expectedVersion) {
      throw ReviewErrors.cardVersionMismatch(id, card.version(), expectedVersion);
    }
    final ReviewCard next =
        card.edited(
            command.meaning().strip(),
            command.note() == null ? "" : command.note().strip(),
            DatabaseInstants.now(clock));
    cards.update(next);
    return views.of(next);
  }
}
