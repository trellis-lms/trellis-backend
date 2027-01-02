package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.grading.policy.StatementMarking;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PracticeReplyValidator implements CommandValidator<PracticeReply> {
  static final int MAX_CHOICES = 100;
  static final int MAX_TYPED = 10_000;

  private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,9}");

  @Override
  public void validate(
      final RequestContext ctx, final PracticeReply reply, final Violations violations) {
    violations.check(
        isId(reply.questionId())
            && (reply.statementId() == null || isId(reply.statementId()))
            && (reply.choiceIds() == null
                || reply.choiceIds().stream().allMatch(id -> isChoice(reply, id))),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.INVALID_ID,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.ANSWERS));
    violations.check(
        reply.choiceIds() == null || reply.choiceIds().size() <= MAX_CHOICES,
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.ANSWERS, 0, MAX_CHOICES));
    violations.check(
        reply.typed() == null || reply.typed().length() <= MAX_TYPED,
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.FIELD_TOO_LONG.formatted(AssessmentMessages.Fields.ANSWERS, MAX_TYPED));
  }

  private static boolean isChoice(final PracticeReply reply, final String id) {
    return reply.statementId() == null
        ? isId(id)
        : StatementMarking.TRUE.equals(id) || StatementMarking.FALSE.equals(id);
  }

  private static boolean isId(final String id) {
    return id != null && ID.matcher(id).matches();
  }
}
