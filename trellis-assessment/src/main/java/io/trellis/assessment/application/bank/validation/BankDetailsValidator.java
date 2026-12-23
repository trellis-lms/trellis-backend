package io.trellis.assessment.application.bank.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import org.springframework.stereotype.Component;

@Component
public class BankDetailsValidator implements CommandValidator<BankDetails> {
  private static final int MAX_LABEL = 120;

  @Override
  public void validate(
      final RequestContext ctx, final BankDetails details, final Violations violations) {
    violations.check(
        !details.name().isEmpty(),
        AssessmentMessages.Fields.NAME,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FIELD_REQUIRED.formatted(AssessmentMessages.Fields.NAME));
    checkLength(violations, AssessmentMessages.Fields.NAME, details.name());
    checkLength(violations, AssessmentMessages.Fields.SUBJECT, details.subject());
  }

  private static void checkLength(
      final Violations violations, final String field, final String value) {
    violations.check(
        value == null || value.length() <= MAX_LABEL,
        field,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(field, MAX_LABEL));
  }
}
