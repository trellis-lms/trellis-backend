package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.library.RecordVideoPositionCommand;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import org.springframework.stereotype.Component;

/** A resume position must lie on the video timeline. */
@Component
public class RecordVideoPositionValidator implements CommandValidator<RecordVideoPositionCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final RecordVideoPositionCommand command,
      final Violations violations) {
    final Long position = command.positionMs();
    violations.check(
        position != null && position >= 0 && position <= VideoLimits.MAX_TIMELINE_MS,
        "positionMs",
        VideoValidationCodes.OUT_OF_RANGE,
        "positionMs must lie on the video timeline");
  }
}
