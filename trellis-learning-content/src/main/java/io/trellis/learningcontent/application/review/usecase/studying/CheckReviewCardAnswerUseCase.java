package io.trellis.learningcontent.application.review.usecase.studying;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.support.ReviewCardLoader;
import io.trellis.learningcontent.application.review.view.TypedAnswerCheckView;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.answer.policy.TypedAnswerCheck;
import io.trellis.learningcontent.domain.review.model.ReviewCard;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Judges what the learner typed for one of their cards against its word, its base form and its
 * readings. Nothing is stored: the rating that follows is the answer.
 */
@Service
@RequiredArgsConstructor
public class CheckReviewCardAnswerUseCase {
  private final VideoLearners learners;
  private final ReviewCardLoader cardLoader;
  private final ValidationPipeline<CheckReviewCardAnswerCommand> validationPipeline;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  // Not read-only: a first visit creates the learner row.
  @Transactional
  @Observed(name = "review.card.check")
  public TypedAnswerCheckView execute(
      final RequestContext ctx, final CheckReviewCardAnswerCommand command) {
    validationPipeline.validate(ctx, command);

    final VideoLearner learner = learners.resolve(ctx);
    final ReviewCard card = cardLoader.requireOwned(learner.id(), command.cardId());
    return new TypedAnswerCheckView(
        TypedAnswerCheck.check(
            command.typed(),
            card.surface(),
            card.cardKey(),
            card.pronunciation(),
            card.language().value()));
  }
}
