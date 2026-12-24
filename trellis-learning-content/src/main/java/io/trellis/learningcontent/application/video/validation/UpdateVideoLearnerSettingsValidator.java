package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.identifying.UpdateVideoLearnerSettingsCommand;
import java.time.DateTimeException;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

/** Validates the IANA time zone of a video learner. */
@Component
public class UpdateVideoLearnerSettingsValidator
    implements CommandValidator<UpdateVideoLearnerSettingsCommand> {
  static final int MAX_TIME_ZONE_LENGTH = 64;

  @Override
  public void validate(
      final RequestContext ctx,
      final UpdateVideoLearnerSettingsCommand command,
      final Violations violations) {
    violations.check(
        isValidZoneId(command.timeZone()),
        "timeZone",
        VideoValidationCodes.INVALID,
        "timeZone must be a valid IANA time zone");
  }

  // ZoneId.of is called only to see whether it throws, so its result is not needed.
  @SuppressWarnings("ResultOfMethodCallIgnored")
  private static boolean isValidZoneId(final String value) {
    if (value == null || value.isBlank() || value.length() > MAX_TIME_ZONE_LENGTH) {
      return false;
    }
    try {
      ZoneId.of(value);
      return true;
    } catch (DateTimeException invalid) {
      return false;
    }
  }
}
