package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.translationprovider.SaveTranslationKeyCommand;
import org.springframework.stereotype.Component;

@Component
public class SaveTranslationKeyValidator implements CommandValidator<SaveTranslationKeyCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final SaveTranslationKeyCommand command,
      final Violations violations) {
    ProviderKeyShape.check(command.key(), violations);
  }
}
