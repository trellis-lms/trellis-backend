package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveProviderKeyCommand;
import io.trellis.learningcontent.domain.video.value.VideoLimits;
import org.springframework.stereotype.Component;

/** Catches a half-copied key; the provider alone decides whether a key works. */
@Component
public class SaveProviderKeyValidator implements CommandValidator<SaveProviderKeyCommand> {

  @Override
  public void validate(
      final RequestContext ctx, final SaveProviderKeyCommand command, final Violations violations) {
    final String key = command.key();
    violations.check(
        key != null
            && key.length() >= VideoLimits.MIN_PROVIDER_KEY
            && key.length() <= VideoLimits.MAX_PROVIDER_KEY
            && key.chars().noneMatch(Character::isWhitespace),
        "key",
        VideoValidationCodes.INVALID,
        "key must be 16 to 200 characters without spaces");
  }
}
