package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.identifying.UpdateVideoLearnerSettingsCommand;
import io.trellis.learningcontent.domain.video.value.StudyTimeZones;
import org.springframework.stereotype.Component;

/** Validates the IANA time zone of a video learner. */
@Component
public class UpdateVideoLearnerSettingsValidator
    implements CommandValidator<UpdateVideoLearnerSettingsCommand> {
  @Override
  public void validate(
      final RequestContext ctx,
      final UpdateVideoLearnerSettingsCommand command,
      final Violations violations) {
    violations.check(
        StudyTimeZones.isSupported(command.timeZone()),
        "timeZone",
        VideoValidationCodes.INVALID,
        "timeZone must be a valid IANA time zone");
  }
}
