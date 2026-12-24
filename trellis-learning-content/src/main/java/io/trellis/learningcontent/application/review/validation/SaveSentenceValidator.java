package io.trellis.learningcontent.application.review.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.review.usecase.saving.SaveSentenceCommand;
import org.springframework.stereotype.Component;

/** Validates a sentence saved as a card. */
@Component
public class SaveSentenceValidator implements CommandValidator<SaveSentenceCommand> {
  private static final String NO_PREFIX = "";

  @Override
  public void validate(
      final RequestContext ctx, final SaveSentenceCommand command, final Violations violations) {
    ReviewFieldRules.segment(
        violations, NO_PREFIX, command.videoId(), command.startMs(), command.endMs());
    ReviewFieldRules.requiredText(
        violations, "sentence", command.sentence(), ReviewTextLimits.SENTENCE);
    ReviewFieldRules.optionalText(
        violations, "translation", command.translation(), ReviewTextLimits.MEANING);
    ReviewFieldRules.language(violations, "language", command.language());
    ReviewFieldRules.optionalText(
        violations, "videoTitle", command.videoTitle(), ReviewTextLimits.VIDEO_TITLE);
  }
}
