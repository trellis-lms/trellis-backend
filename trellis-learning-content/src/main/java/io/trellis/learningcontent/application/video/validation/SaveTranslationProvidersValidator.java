package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.api.dto.TranslationAiProvider;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationProvidersCommand;
import io.trellis.learningcontent.domain.video.value.TranslationProviderSetting;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SaveTranslationProvidersValidator
    implements CommandValidator<SaveTranslationProvidersCommand> {
  private static final String PROVIDERS = "providers";

  @Override
  public void validate(
      final RequestContext ctx,
      final SaveTranslationProvidersCommand command,
      final Violations violations) {
    final List<TranslationAiProvider> named =
        command.settings().stream().map(TranslationProviderSetting::provider).toList();
    violations.check(
        named.size() == TranslationAiProvider.values().length
            && named.stream().distinct().count() == named.size(),
        PROVIDERS,
        VideoValidationCodes.INVALID,
        "every provider must be listed once");
    command.settings().forEach(setting -> TranslationModelName.check(setting.model(), violations));

    command.settings().forEach(setting -> checkCharacterLimit(setting, violations));

    within(
        command.dailyRequestsPerUser(),
        VideoLimits.MAX_DAILY_TRANSLATION_REQUESTS_PER_USER,
        "dailyRequestsPerUser",
        violations);
    within(
        command.dailyRequestsTotal(),
        VideoLimits.MAX_DAILY_TRANSLATION_REQUESTS_TOTAL,
        "dailyRequestsTotal",
        violations);
    within(
        command.maxTranscriptChars(),
        VideoLimits.MAX_TRANSLATED_TRANSCRIPT_CHARS,
        "maxTranscriptChars",
        violations);
  }

  private static void checkCharacterLimit(
      final TranslationProviderSetting setting, final Violations violations) {
    final Long limit = setting.monthlyCharLimit();
    violations.check(
        limit == null
            || (setting.provider().meteredByCharacter()
                && limit >= 0
                && limit <= VideoLimits.MAX_MONTHLY_TRANSLATION_CHARACTERS),
        "monthlyCharLimit",
        VideoValidationCodes.OUT_OF_RANGE,
        "monthlyCharLimit is out of range");
  }

  private static void within(
      final Integer value, final int max, final String field, final Violations violations) {
    violations.check(
        value == null || (value >= 0 && value <= max),
        field,
        VideoValidationCodes.OUT_OF_RANGE,
        field + " is out of range");
  }
}
