package io.trellis.learningcontent.application.wordmeaning.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import io.trellis.learningcontent.application.wordmeaning.usecase.LookUpWordMeaningCommand;
import io.trellis.learningcontent.domain.video.value.LanguageCode;
import io.trellis.learningcontent.domain.wordmeaning.policy.WordKeys;
import org.springframework.stereotype.Component;

/** Keeps a lookup to a word of a caption line: the text goes to a paid provider. */
@Component
public class WordMeaningValidator implements CommandValidator<LookUpWordMeaningCommand> {
  private static final int MAX_WORD = 60;
  private static final int MAX_LINE = 500;
  private static final String WORD = "word";
  private static final String LINE = "line";

  @Override
  public void validate(
      final RequestContext ctx,
      final LookUpWordMeaningCommand command,
      final Violations violations) {
    final boolean hasWord =
        command.word() != null && !command.word().isBlank() && command.word().length() <= MAX_WORD;
    violations.check(
        hasWord, WORD, VideoValidationCodes.INVALID, "word must be 1 to 60 characters");
    final boolean hasLine =
        command.line() != null && !command.line().isBlank() && command.line().length() <= MAX_LINE;
    violations.check(
        hasLine, LINE, VideoValidationCodes.INVALID, "line must be 1 to 500 characters");
    violations.check(
        !hasWord || !hasLine || WordKeys.isInLine(command.word(), command.line()),
        WORD,
        VideoValidationCodes.INVALID,
        "word must be in the line");
    violations.check(
        LanguageCode.isKept(command.sourceLanguage()),
        "sourceLanguage",
        VideoValidationCodes.UNSUPPORTED,
        "sourceLanguage must be a supported language code");
    violations.check(
        LanguageCode.isSupported(command.targetLanguage()),
        "targetLanguage",
        VideoValidationCodes.UNSUPPORTED,
        "targetLanguage must be a supported language code");
  }
}
