package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.time.Clock;
import java.time.Duration;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PracticeRunCommandValidator implements CommandValidator<PracticeRunCommand> {
  static final int MAX_ANSWERS = 2_000;

  /** How late a run may arrive, for a device that was offline; older days are not filled in. */
  static final int MAX_AGE_DAYS = 7;

  private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");
  private final Clock clock;
  private final PracticeReplyValidator replies;

  @Override
  public void validate(
      final RequestContext ctx, final PracticeRunCommand command, final Violations violations) {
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
    violations.check(
        command.mode() != PracticeRunMode.FLASHCARD
            || command.answers().stream().allMatch(reply -> reply.isKnown() != null),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.FLASHCARD_VERDICT_REQUIRED.formatted(AssessmentMessages.Fields.ANSWERS));
    violations.check(
        command.practisedAt() == null
            || !command
                .practisedAt()
                .isBefore(clock.instant().minus(Duration.ofDays(MAX_AGE_DAYS))),
        AssessmentMessages.Fields.PRACTISED_AT,
        AssessmentViolationCodes.WINDOW,
        AssessmentMessages.RUN_TOO_OLD.formatted(
            AssessmentMessages.Fields.PRACTISED_AT, MAX_AGE_DAYS));
  }
}
