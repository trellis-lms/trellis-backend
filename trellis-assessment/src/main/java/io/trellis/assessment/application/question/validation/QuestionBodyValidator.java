package io.trellis.assessment.application.question.validation;

import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.policy.QuestionBodyRules;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

@Component
public class QuestionBodyValidator implements CommandValidator<QuestionBody> {

  @Override
  public void validate(
      final RequestContext ctx, final QuestionBody body, final Violations violations) {
    QuestionBodyRules.check(body, "", violations);
  }
}
