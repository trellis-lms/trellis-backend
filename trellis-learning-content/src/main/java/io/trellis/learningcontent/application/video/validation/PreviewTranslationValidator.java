package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.translationprovider.PreviewTranslationCommand;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import java.util.List;
import org.springframework.stereotype.Component;

/** A trial costs money, so it is a few short lines. */
@Component
public class PreviewTranslationValidator implements CommandValidator<PreviewTranslationCommand> {
  static final int MAX_LINES = 20;
  static final int MAX_CHARACTERS = 2_000;

  @Override
  public void validate(
      final RequestContext ctx,
      final PreviewTranslationCommand command,
      final Violations violations) {
    final List<String> lines = command.lines();
    violations.check(
        !lines.isEmpty()
            && lines.size() <= MAX_LINES
            && lines.stream().mapToInt(String::length).sum() <= MAX_CHARACTERS,
        "text",
        VideoValidationCodes.OUT_OF_RANGE,
        "text must be 1 to 20 lines of 2000 characters in all");
    violations.check(
        LanguageCode.isSupported(command.sourceLanguage()),
        "sourceLanguage",
        VideoValidationCodes.INVALID,
        "sourceLanguage is not supported");
    violations.check(
        LanguageCode.isSupported(command.targetLanguage()),
        "targetLanguage",
        VideoValidationCodes.INVALID,
        "targetLanguage is not supported");
    if (command.model() != null) {
      TranslationModelName.check(command.model(), violations);
    }
  }
}
