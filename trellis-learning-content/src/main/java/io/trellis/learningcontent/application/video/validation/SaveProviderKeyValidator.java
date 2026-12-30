package io.trellis.learningcontent.application.video.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import io.trellis.learningcontent.application.video.usecase.captionsource.SaveProviderKeyCommand;
import org.springframework.stereotype.Component;

@Component
public class SaveProviderKeyValidator implements CommandValidator<SaveProviderKeyCommand> {

  @Override
  public void validate(
      final RequestContext ctx, final SaveProviderKeyCommand command, final Violations violations) {
    ProviderKeyShape.check(command.key(), violations);
  }
}
