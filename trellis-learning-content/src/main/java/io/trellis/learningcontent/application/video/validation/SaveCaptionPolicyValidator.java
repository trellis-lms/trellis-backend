package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.CaptionSource;
import io.trellis.learningcontent.application.video.support.CaptionSourceAvailability;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveCaptionPolicyCommand;
import io.trellis.learningcontent.domain.video.value.CaptionSourceSetting;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The whole list, every source once, with caps inside what the screen can show. */
@Component
@RequiredArgsConstructor
public class SaveCaptionPolicyValidator implements CommandValidator<SaveCaptionPolicyCommand> {
  private static final String SOURCES = "sources";
  private static final String REQUESTS = "dailyRequestsPerUser";

  private final CaptionSourceAvailability availability;

  @Override
  public void validate(
      final RequestContext ctx,
      final SaveCaptionPolicyCommand command,
      final Violations violations) {
    final List<CaptionSourceSetting> settings = command.settings();
    final boolean complete =
        settings.size() == CaptionSource.values().length
            && settings.stream()
                .map(CaptionSourceSetting::source)
                .filter(Objects::nonNull)
                .collect(() -> EnumSet.noneOf(CaptionSource.class), EnumSet::add, EnumSet::addAll)
                .containsAll(Arrays.asList(CaptionSource.values()));
    violations.check(
        complete, SOURCES, VideoValidationCodes.INVALID, "sources must list every source once");

    violations.check(
        settings.stream()
            .allMatch(
                setting ->
                    within(setting.dailyCostCapMicros(), VideoLimits.MAX_CAPTION_COST_CAP_MICROS)
                        && within(setting.dailyCallCap(), VideoLimits.MAX_CAPTION_CALL_CAP)),
        SOURCES,
        VideoValidationCodes.OUT_OF_RANGE,
        "a daily cap is outside the allowed range");

    violations.check(
        within(command.dailyRequestsPerUser(), VideoLimits.MAX_DAILY_TRANSCRIPT_REQUESTS),
        REQUESTS,
        VideoValidationCodes.OUT_OF_RANGE,
        "the daily transcript requests per person are outside the allowed range");

    violations.check(
        settings.stream()
            .filter(setting -> setting.enabled() && setting.source() != null)
            .allMatch(setting -> availability.isAvailable(setting.source())),
        SOURCES,
        VideoValidationCodes.NOT_ALLOWED,
        "a source without a worker adapter cannot be turned on");
  }

  private static boolean within(final Number cap, final long maximum) {
    return cap == null || (cap.longValue() >= 0 && cap.longValue() <= maximum);
  }
}
