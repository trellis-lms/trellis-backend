package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.publiclibrary.SetVideoVisibilityCommand;
import org.springframework.stereotype.Component;

/** Hiding needs a reason; showing again may carry one. */
@Component
public class SetVideoVisibilityValidator implements CommandValidator<SetVideoVisibilityCommand> {
  public static final int MAX_REASON = 500;
  private static final String FIELD_REASON = "reason";

  @Override
  public void validate(
      final RequestContext ctx,
      final SetVideoVisibilityCommand command,
      final Violations violations) {
    violations.check(
        !command.hidden() || command.reason() != null,
        FIELD_REASON,
        VideoValidationCodes.REQUIRED,
        "reason is required to hide a video");
    violations.check(
        command.reason() == null || command.reason().length() <= MAX_REASON,
        FIELD_REASON,
        VideoValidationCodes.TOO_LONG,
        "reason must be at most " + MAX_REASON + " characters");
  }
}
