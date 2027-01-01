package io.trellis.assessment.domain.selfstudy.policy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.model.Share;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.question.model.AnswerKey;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockAnswer;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import io.trellis.assessment.domain.selfstudy.model.MockQuestion;
import io.trellis.assessment.domain.selfstudy.model.MockScore;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Marks a mock exam by the rules of a class exam, each question worth the same. Essays are left to
 * the learner and count for nothing either way.
 */
public final class MockExamMarking {
  private static final BigDecimal OUT_OF = BigDecimal.TEN;
  private static final int DECIMALS = 2;
  private static final int SHARE_DECIMALS = 8;

  private MockExamMarking() {}

  public static MockScore score(
      final List<MockQuestion> questions, final List<MockAnswer> answers) {
    final Map<String, MockAnswer> given = byQuestion(answers);
    BigDecimal earned = BigDecimal.ZERO;
    int right = 0;
    int marked = 0;
    for (final MockQuestion question : questions) {
      final Optional<Share> share = share(question, given.get(question.id()));
      if (share.isEmpty()) {
        continue;
      }
      marked++;
      if (markOf(share.get()) == MockMark.CORRECT) {
        right++;
      }
      earned =
          earned.add(
              BigDecimal.valueOf(share.get().earned())
                  .divide(
                      BigDecimal.valueOf(share.get().of()), SHARE_DECIMALS, RoundingMode.HALF_UP));
    }
    final BigDecimal points =
        marked == 0
            ? null
            : earned
                .multiply(OUT_OF)
                .divide(BigDecimal.valueOf(marked), DECIMALS, RoundingMode.HALF_UP);
    return new MockScore(points, right, marked);
  }

  public static MockMark mark(final MockQuestion question, final MockAnswer answer) {
    return share(question, answer).map(MockExamMarking::markOf).orElse(MockMark.SELF_CHECK);
  }

  public static Map<String, MockAnswer> byQuestion(final List<MockAnswer> answers) {
    return answers.stream()
        .collect(Collectors.toMap(MockAnswer::questionId, Function.identity(), (a, b) -> b));
  }

  private static MockMark markOf(final Share share) {
    if (share.earned() == share.of()) {
      return MockMark.CORRECT;
    }
    return share.earned() == 0 ? MockMark.WRONG : MockMark.PARTIAL;
  }

  private static Optional<Share> share(final MockQuestion question, final MockAnswer answer) {
    if (question.kind() == MistakeKind.ESSAY) {
      return Optional.empty();
    }
    return ObjectiveMarking.mark(body(question), response(answer), StatementScoring.PARTIAL);
  }

  private static QuestionBody body(final MockQuestion question) {
    final List<String> correct =
        question.choices().stream()
            .filter(MockQuestion.Choice::correct)
            .map(MockQuestion.Choice::id)
            .toList();
    final QuestionType type =
        switch (question.kind()) {
          case SINGLE -> QuestionType.SINGLE_CHOICE;
          case MULTIPLE -> QuestionType.MULTIPLE_CHOICE;
          case STATEMENTS -> QuestionType.TRUE_FALSE_GROUP;
          case FILL_BLANK -> QuestionType.SHORT_ANSWER;
          default -> null;
        };
    if (type == null) {
      return null;
    }
    final List<StatementAnswer> statements =
        type == QuestionType.TRUE_FALSE_GROUP
            ? question.choices().stream()
                .map(choice -> new StatementAnswer(choice.id(), choice.correct()))
                .toList()
            : null;
    final List<String> accepted =
        type == QuestionType.SHORT_ANSWER && question.answer() != null
            ? List.of(question.answer())
            : null;
    return new QuestionBody(
        type,
        question.prompt(),
        null,
        new AnswerKey(correct, null, statements, accepted, null, null),
        null,
        null,
        null,
        null,
        null);
  }

  private static AnswerResponse response(final MockAnswer answer) {
    if (answer == null) {
      return null;
    }
    return new AnswerResponse(
        answer.choiceIds(),
        null,
        answer.statements().stream()
            .map(
                statement ->
                    new AnswerResponse.StatementValue(statement.choiceId(), statement.value()))
            .toList(),
        answer.text(),
        null,
        null);
  }
}
