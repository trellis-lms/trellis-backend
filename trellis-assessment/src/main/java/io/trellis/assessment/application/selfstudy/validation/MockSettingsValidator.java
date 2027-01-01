package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class MockSettingsValidator implements CommandValidator<StartMockExamCommand> {
  static final int MAX_MINUTES = 300;
  private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");

  @Override
  public void validate(
      final RequestContext ctx, final StartMockExamCommand command, final Violations violations) {
    violations.check(
        CLIENT_ID.matcher(command.clientAttemptId()).matches(),
        AssessmentMessages.Fields.CLIENT_ATTEMPT_ID,
        AssessmentViolationCodes.INVALID_ID,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.CLIENT_ATTEMPT_ID));
    final Integer count = command.settings().questionCount();
    violations.check(
        count == null || count > 0,
        AssessmentMessages.Fields.QUESTION_COUNT,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.QUESTION_COUNT));
    final Integer minutes = command.settings().timeLimitMinutes();
    violations.check(
        minutes == null || minutes > 0 && minutes <= MAX_MINUTES,
        AssessmentMessages.Fields.TIME_LIMIT,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.TIME_LIMIT));
  }
}
