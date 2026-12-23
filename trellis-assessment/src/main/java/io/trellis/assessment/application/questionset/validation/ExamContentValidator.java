package io.trellis.assessment.application.questionset.validation;

import io.trellis.assessment.domain.questionset.model.ExamContent;
import io.trellis.assessment.domain.questionset.policy.ExamContentRules;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

@Component
public class ExamContentValidator implements CommandValidator<ExamContent> {

  @Override
  public void validate(
      final RequestContext ctx, final ExamContent exam, final Violations violations) {
    ExamContentRules.check(exam, violations);
  }
}
