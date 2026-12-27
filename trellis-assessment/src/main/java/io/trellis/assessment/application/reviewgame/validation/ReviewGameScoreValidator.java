package io.trellis.assessment.application.reviewgame.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameScoreCommand;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

/**
 * The player counts the game's points, so only what the timed game can reach is taken: every answer
 * is worth a multiple of ten, and sixty seconds hold fewer than 3000 points.
 */
@Component
public class ReviewGameScoreValidator implements CommandValidator<SaveReviewGameScoreCommand> {
  static final int MAX_SCORE = 3000;
  static final int STEP = 10;

  @Override
  public void validate(
      final RequestContext ctx,
      final SaveReviewGameScoreCommand command,
      final Violations violations) {
    violations.check(
        command.score() >= 0 && command.score() <= MAX_SCORE && command.score() % STEP == 0,
        AssessmentMessages.Fields.SCORE_POINTS,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.NUMBER_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.SCORE_POINTS, 0, MAX_SCORE));
  }
}
