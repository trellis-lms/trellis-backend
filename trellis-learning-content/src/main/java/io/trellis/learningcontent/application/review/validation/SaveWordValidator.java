package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.saving.SaveWordCommand;
import io.trellis.learningcontent.application.video.validation.VideoValidationCodes;
import java.util.List;
import org.springframework.stereotype.Component;

/** Validates a saved word and its sentence. */
@Component
public class SaveWordValidator implements CommandValidator<SaveWordCommand> {
  private static final String SOURCE = "source.";

  @Override
  public void validate(
      final RequestContext ctx, final SaveWordCommand command, final Violations violations) {
    ReviewFieldRules.requiredText(
        violations, "surface", command.surface(), ReviewTextLimits.SURFACE);
    ReviewFieldRules.optionalText(
        violations, "meaning", command.meaning(), ReviewTextLimits.MEANING);
    ReviewFieldRules.language(violations, "language", command.language());
    final List<String> pronunciation = command.pronunciation();
    violations.check(
        pronunciation == null
            || pronunciation.size() <= ReviewTextLimits.PRONUNCIATION_ITEMS
                && pronunciation.stream()
                    .allMatch(
                        item ->
                            item != null && item.length() <= ReviewTextLimits.PRONUNCIATION_ITEM),
        "pronunciation",
        VideoValidationCodes.TOO_MANY,
        "pronunciation must be at most 10 readings of 200 characters");
    final SaveWordCommand.SentenceSource source = command.source();
    if (source == null) {
      violations.add("source", VideoValidationCodes.REQUIRED, "source is required");
      return;
    }
    ReviewFieldRules.segment(
        violations, SOURCE, source.videoId(), source.startMs(), source.endMs());
    ReviewFieldRules.requiredText(
        violations, SOURCE + "sentence", source.sentence(), ReviewTextLimits.SENTENCE);
  }
}
