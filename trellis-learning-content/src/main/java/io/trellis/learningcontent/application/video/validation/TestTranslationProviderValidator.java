package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.translationprovider.TestTranslationProviderCommand;
import org.springframework.stereotype.Component;

@Component
public class TestTranslationProviderValidator
    implements CommandValidator<TestTranslationProviderCommand> {

  @Override
  public void validate(
      final RequestContext ctx,
      final TestTranslationProviderCommand command,
      final Violations violations) {
    if (command.model() != null) {
      TranslationModelName.check(command.model(), violations);
    }
  }
}
