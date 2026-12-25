package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.selfstudy.model.PracticeOutcome;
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
  static final int MAX_OUTCOMES = 2_000;
  static final int MAX_SCORE = 1_000_000;

  /** How late a run may arrive, for a device that was offline; older days are not filled in. */
  static final int MAX_AGE_DAYS = 7;

  private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9_-]{1,100}");
  private static final Pattern QUESTION_ID = Pattern.compile("[1-9][0-9]{0,9}");

  private final Clock clock;

  @Override
  public void validate(
      final RequestContext ctx, final PracticeRunCommand command, final Violations violations) {
    violations.check(
        CLIENT_ID.matcher(command.clientRunId()).matches(),
        AssessmentMessages.Fields.CLIENT_RUN_ID,
        AssessmentViolationCodes.INVALID_ID,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.CLIENT_RUN_ID));
    violations.check(
        command.score() == null || command.score() >= 0 && command.score() <= MAX_SCORE,
        AssessmentMessages.Fields.SCORE,
        AssessmentViolationCodes.RANGE,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.SCORE));
    violations.check(
        command.score() != null || !command.outcomes().isEmpty(),
        AssessmentMessages.Fields.OUTCOMES,
        AssessmentViolationCodes.REQUIRED,
        AssessmentMessages.RUN_EMPTY.formatted(AssessmentMessages.Fields.OUTCOMES));
    violations.check(
        command.outcomes().size() <= MAX_OUTCOMES,
        AssessmentMessages.Fields.OUTCOMES,
        AssessmentViolationCodes.COUNT,
        AssessmentMessages.FIELD_COUNT_OUT_OF_RANGE.formatted(
            AssessmentMessages.Fields.OUTCOMES, 0, MAX_OUTCOMES));
    violations.check(
        command.outcomes().stream()
            .map(PracticeOutcome::questionId)
            .allMatch(id -> id != null && QUESTION_ID.matcher(id).matches()),
        AssessmentMessages.Fields.OUTCOMES,
        AssessmentViolationCodes.INVALID_ID,
        AssessmentMessages.FIELD_OUT_OF_RANGE.formatted(AssessmentMessages.Fields.OUTCOMES));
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
