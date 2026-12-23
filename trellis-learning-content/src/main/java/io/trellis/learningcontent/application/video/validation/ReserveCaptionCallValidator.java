package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReserveCaptionCallCommand;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class ReserveCaptionCallValidator implements CommandValidator<ReserveCaptionCallCommand> {
  private static final Pattern KEY = Pattern.compile("[A-Za-z0-9._:-]{1,128}");

  @Override
  public void validate(
      final RequestContext ctx,
      final ReserveCaptionCallCommand command,
      final Violations violations) {
    violations.check(
        command.key() != null && KEY.matcher(command.key()).matches(),
        "key",
        VideoValidationCodes.INVALID,
        "key must be 1 to 128 letters, digits or . _ : -");
    violations.check(
        command.costMicros() >= 0 && command.costMicros() <= VideoLimits.MAX_CALL_COST_MICROS,
        "costMicros",
        VideoValidationCodes.OUT_OF_RANGE,
        "costMicros is outside the allowed range");
  }
}
