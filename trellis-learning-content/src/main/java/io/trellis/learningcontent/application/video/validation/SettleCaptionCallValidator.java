package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.captionsource.SettleCaptionCallCommand;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import org.springframework.stereotype.Component;

@Component
public class SettleCaptionCallValidator implements CommandValidator<SettleCaptionCallCommand> {
  @Override
  public void validate(
      final RequestContext ctx,
      final SettleCaptionCallCommand command,
      final Violations violations) {
    violations.check(
        command.costMicros() >= 0 && command.costMicros() <= VideoLimits.MAX_CALL_COST_MICROS,
        "costMicros",
        VideoValidationCodes.OUT_OF_RANGE,
        "costMicros is outside the allowed range");
    violations.check(
        command.durationMs() >= 0 && command.durationMs() <= VideoLimits.MAX_TIMELINE_MS,
        "durationMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "durationMs is outside the allowed range");
  }
}
