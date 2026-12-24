package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.managing.UpdateReviewCardCommand;
import org.springframework.stereotype.Component;

/** Validates an edit of a card's meaning and note. */
@Component
public class UpdateReviewCardValidator implements CommandValidator<UpdateReviewCardCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final UpdateReviewCardCommand command,
      final Violations violations) {
    ReviewFieldRules.requiredText(
        violations, "meaning", command.meaning(), ReviewTextLimits.MEANING);
    ReviewFieldRules.optionalText(violations, "note", command.note(), ReviewTextLimits.NOTE);
  }
}
