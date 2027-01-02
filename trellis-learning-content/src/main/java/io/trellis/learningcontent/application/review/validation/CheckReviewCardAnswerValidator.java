package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.studying.CheckReviewCardAnswerCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import org.springframework.stereotype.Component;

@Component
public class CheckReviewCardAnswerValidator
    implements CommandValidator<CheckReviewCardAnswerCommand> {
  static final int MAX_TYPED_LENGTH = 1_000;

  @Override
  public void validate(
      final RequestContext ctx,
      final CheckReviewCardAnswerCommand command,
      final Violations violations) {
    violations.check(
        command.typed() != null && !command.typed().isBlank(),
        "typed",
        VideoValidationCodes.REQUIRED,
        "typed is required");
    violations.check(
        command.typed() == null || command.typed().length() <= MAX_TYPED_LENGTH,
        "typed",
        VideoValidationCodes.TOO_LONG,
        "typed is too long");
  }
}
