package io.trellis.classroom.application.classpost.validation;

import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

@Component
public class PostDetailsValidator implements CommandValidator<PostDetails> {
  @Override
  public void validate(
      final RequestContext ctx, final PostDetails details, final Violations violations) {
    PostRules.check(details, violations);
  }
}
