package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.captionsource.ReportCaptionStatusCommand;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * A rest stops every worker from using a source, so it is bounded and names the key it is about.
 */
@Component
public class ReportCaptionStatusValidator implements CommandValidator<ReportCaptionStatusCommand> {
  static final String FIELD_RESTS = "rests";

  @Override
  public void validate(
      final RequestContext ctx,
      final ReportCaptionStatusCommand command,
      final Violations violations) {
    final Instant latest = ctx.requestTime().plus(VideoLimits.MAX_CAPTION_REST);
    final List<ReportCaptionStatusCommand.Rest> rests = command.rests();

    for (int index = 0; index < rests.size(); index++) {
      final ReportCaptionStatusCommand.Rest rest = rests.get(index);
      final String at = FIELD_RESTS + "[" + index + "]";
      violations.check(
          !rest.until().isAfter(latest),
          at + ".until",
          VideoValidationCodes.INVALID,
          "until must be at most " + VideoLimits.MAX_CAPTION_REST.toHours() + " hours from now");
      violations.check(
          rest.source().provider().isEmpty() || rest.keyRevision() != null,
          at + ".keyRevision",
          VideoValidationCodes.REQUIRED,
          "keyRevision is required for a source with an account");
    }
  }
}
