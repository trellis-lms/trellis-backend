package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.error.AssessmentMessages;
import io.trellis.assessment.api.error.AssessmentViolationCodes;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.common.context.RequestContext;
import io.trellis.common.validation.CommandValidator;
import io.trellis.common.validation.Violations;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class MockAnswersValidator implements CommandValidator<MockAnswersCommand> {
  static final int MAX_TEXT = 10_000;
  private static final char NUL = 0;

  @Override
  public void validate(
      final RequestContext ctx, final MockAnswersCommand command, final Violations violations) {
    final Map<String, MockQuestion> asked =
        command.questions().stream()
            .collect(Collectors.toMap(MockQuestion::id, Function.identity()));
    final Set<String> seen = new HashSet<>();
    violations.check(
        command.answers().stream()
            .allMatch(
                answer -> asked.containsKey(answer.questionId()) && seen.add(answer.questionId())),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.ANSWER_FOREIGN);
    violations.check(
        command.answers().stream()
            .allMatch(
                answer ->
                    !asked.containsKey(answer.questionId())
                        || fits(asked.get(answer.questionId()), answer)),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.ANSWER_FOREIGN);
    violations.check(
        command.answers().stream().allMatch(answer -> answer.text().length() <= MAX_TEXT),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.TOO_LONG,
        AssessmentMessages.FIELD_TOO_LONG.formatted(AssessmentMessages.Fields.ANSWERS, MAX_TEXT));
    violations.check(
        command.answers().stream().allMatch(answer -> answer.text().indexOf(NUL) < 0),
        AssessmentMessages.Fields.ANSWERS,
        AssessmentViolationCodes.NOT_ALLOWED,
        AssessmentMessages.FIELD_UNREADABLE.formatted(AssessmentMessages.Fields.ANSWERS));
  }

  private static boolean fits(final MockQuestion question, final MockAnswer answer) {
    final Set<String> choices =
        question.choices().stream().map(MockQuestion.Choice::id).collect(Collectors.toSet());
    final Set<String> statements = new HashSet<>();
    return choices.containsAll(answer.choiceIds())
        && answer.statements().stream()
            .allMatch(
                statement ->
                    choices.contains(statement.choiceId()) && statements.add(statement.choiceId()));
  }
}
