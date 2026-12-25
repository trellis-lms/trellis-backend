package io.trellis.learningcontent.application.review.usecase.settings;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.RequiresFeature;
import io.trellis.common.aop.RequiresPermission;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.ValidationPipeline;
import io.trellis.learningcontent.api.error.ReviewErrors;
import io.trellis.learningcontent.api.security.VideoFeatureFlags;
import io.trellis.learningcontent.api.security.VideoPermissions;
import io.trellis.learningcontent.application.review.mapper.ReviewSettingsMapper;
import io.trellis.learningcontent.application.review.view.ReviewSettingsView;
import io.trellis.learningcontent.application.video.port.VideoLearnerRepository;
import io.trellis.learningcontent.application.video.support.DatabaseInstants;
import io.trellis.learningcontent.application.video.support.VideoLearners;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves the study settings against the version the screen read ({@code If-Match}); a change made
 * meanwhile on another device answers 412. The daily limits themselves are fixed.
 */
@Service
@RequiredArgsConstructor
public class UpdateReviewSettingsUseCase {
  private final VideoLearners learners;
  private final VideoLearnerRepository learnerRepository;
  private final ValidationPipeline<UpdateReviewSettingsCommand> validationPipeline;
  private final Clock clock;

  @RequiresFeature(flag = VideoFeatureFlags.TRANSCRIPTS)
  @RequiresPermission(anyOf = VideoPermissions.STUDY)
  @Transactional
  @Observed(name = "review.settings.update")
  public ReviewSettingsView execute(
      final RequestContext ctx,
      final long expectedVersion,
      final UpdateReviewSettingsCommand command) {
    validationPipeline.validate(ctx, command);
    final VideoLearner learner = learners.resolve(ctx);
    if (learner.version() != expectedVersion) {
      throw ReviewErrors.settingsVersionMismatch(learner.version(), expectedVersion);
    }
    final VideoLearner next =
        learner.withStudySettings(
            command.sentenceCardsAutomatic(),
            command.sentenceCardsPerDay(),
            command.dailyGoalMinutes() == null
                ? learner.dailyGoalMinutes()
                : command.dailyGoalMinutes(),
            DatabaseInstants.now(clock));
    if (!learnerRepository.updateStudySettings(next)) {
      throw ReviewErrors.settingsVersionMismatch(learner.version() + 1, expectedVersion);
    }
    return ReviewSettingsMapper.toView(next);
  }
}
