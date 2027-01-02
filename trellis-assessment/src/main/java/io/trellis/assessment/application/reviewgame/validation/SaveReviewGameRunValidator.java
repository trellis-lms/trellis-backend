package io.trellis.assessment.application.reviewgame.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.application.reviewgame.usecase.recording.SaveReviewGameRunCommand;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SaveReviewGameRunValidator implements CommandValidator<SaveReviewGameRunCommand> {
  /** More than a sixty second game can hold; it also caps a score below 3000. */
  static final int MAX_ANSWERS = 100;

  private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");

  private final ReviewGameReplyValidator replies;

  @Override
  public void validate(
      final RequestContext ctx,
      final SaveReviewGameRunCommand command,
      final Violations violations) {
    violations.check(
        CLIENT_ID.matcher(command.clientRunId()).matches(),
        AssessmentMessages.Fields.CLIENT_RUN_ID,
        AssessmentViolationCodes.INVALID_ID,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.CLIENT_RUN_ID));
    violations.check(
        command.answers().size() <= MAX_ANSWERS,
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.ANSWERS, 0, MAX_ANSWERS));
    command.answers().forEach(reply -> replies.validate(ctx, reply, violations));
  }
}
