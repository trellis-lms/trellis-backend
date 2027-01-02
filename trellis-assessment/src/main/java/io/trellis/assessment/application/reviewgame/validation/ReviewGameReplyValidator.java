package io.trellis.assessment.application.reviewgame.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class ReviewGameReplyValidator implements CommandValidator<ReviewGameReply> {
  static final int MAX_CHOICES = 100;
  static final int MAX_TYPED = 10_000;

  private static final Pattern CONTENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");

  @Override
  public void validate(
      final RequestContext ctx, final ReviewGameReply reply, final Violations violations) {
    violations.check(
        isId(reply.questionId())
            && (reply.statementId() == null || isId(reply.statementId()))
            && (reply.choiceIds() == null
                || reply.choiceIds().stream().allMatch(ReviewGameReplyValidator::isId)),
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

  private static boolean isId(final String id) {
    return id != null && CONTENT_ID.matcher(id).matches();
  }
}
