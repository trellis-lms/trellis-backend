package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.settings.UpdateReviewSettingsCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.domain.video.model.VideoLearner;
import org.springframework.stereotype.Component;

/** Validates the sentence card settings. */
@Component
public class UpdateReviewSettingsValidator
    implements CommandValidator<UpdateReviewSettingsCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final UpdateReviewSettingsCommand command,
      final Violations violations) {
    violations.check(
        command.sentenceCardsAutomatic() != null,
        "sentenceCardsAutomatic",
        VideoValidationCodes.REQUIRED,
        "sentenceCardsAutomatic is required");
    violations.check(
        command.sentenceCardsPerDay() != null
            && command.sentenceCardsPerDay() >= 0
            && command.sentenceCardsPerDay() <= VideoLearner.MAX_SENTENCE_CARDS_PER_DAY,
        "sentenceCardsPerDay",
        VideoValidationCodes.OUT_OF_RANGE,
        "sentenceCardsPerDay must be between 0 and 20");
    violations.check(
        command.dailyGoalMinutes() == null
            || command.dailyGoalMinutes() >= VideoLearner.MIN_DAILY_GOAL_MINUTES
                && command.dailyGoalMinutes() <= VideoLearner.MAX_DAILY_GOAL_MINUTES,
        "dailyGoalMinutes",
        VideoValidationCodes.OUT_OF_RANGE,
        "dailyGoalMinutes must be between 5 and 240");
  }
}
