package io.trellis.assessment.domain.reviewgame.policy;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.StatementScoring;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.grading.model.AnswerVerdict;
import io.trellis.assessment.domain.grading.policy.ObjectiveMarking;
import io.trellis.assessment.domain.grading.policy.StatementMarking;
import io.trellis.assessment.domain.question.model.ContentEntry;
import io.trellis.assessment.domain.question.model.QuestionBody;
import io.trellis.assessment.domain.question.model.StatementAnswer;
import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import io.trellis.assessment.domain.selfstudy.model.MockMark;
import java.util.List;
import java.util.Optional;

/** Marks one answer to a question of a released paper by the rules of the exam. */
public final class ReviewGameMarking {
  private ReviewGameMarking() {}

  /** Empty when the reply names a statement the question does not have. */
  public static Optional<AnswerVerdict> mark(
      final MistakeKind kind, final QuestionBody body, final ReviewGameReply reply) {
    if (kind == MistakeKind.STATEMENTS && reply.statementId() != null) {
      return statement(body, reply);
    }
    final MockMark mark =
        ObjectiveMarking.mark(body, response(kind, body, reply), StatementScoring.PARTIAL)
            .map(MockMark::of)
            .orElse(MockMark.SELF_CHECK);
    return Optional.of(new AnswerVerdict(mark, correctChoices(kind, body), accepted(kind, body)));
  }

  private static Optional<AnswerVerdict> statement(
      final QuestionBody body, final ReviewGameReply reply) {
    return body.answerKey().statementAnswers().stream()
        .filter(key -> key.statementId().equals(reply.statementId()))
        .findFirst()
        .map(key -> StatementMarking.mark(key.statementIsTrue(), reply.choiceIds()));
  }

  private static AnswerResponse response(
      final MistakeKind kind, final QuestionBody body, final ReviewGameReply reply) {
    final List<String> choices = reply.choiceIds();
    return new AnswerResponse(
        choices,
        kind == MistakeKind.TRUE_FALSE ? truth(choices) : null,
        kind == MistakeKind.STATEMENTS ? statements(body.content().statements(), choices) : null,
        reply.typed(),
        null,
        null);
  }

  private static Boolean truth(final List<String> choices) {
    if (List.of(StatementMarking.TRUE).equals(choices)) {
      return Boolean.TRUE;
    }
    return List.of(StatementMarking.FALSE).equals(choices) ? Boolean.FALSE : null;
  }

  /** A true/false group is answered by choosing the statements that are true. */
  private static List<AnswerResponse.StatementValue> statements(
      final List<ContentEntry> asked, final List<String> choices) {
    if (choices == null) {
      return List.of();
    }
    return asked.stream()
        .map(entry -> new AnswerResponse.StatementValue(entry.id(), choices.contains(entry.id())))
        .toList();
  }

  private static List<String> correctChoices(final MistakeKind kind, final QuestionBody body) {
    return switch (kind) {
      case SINGLE, MULTIPLE -> body.answerKey().correctOptionIds();
      case TRUE_FALSE ->
          List.of(
              Boolean.TRUE.equals(body.answerKey().correct())
                  ? StatementMarking.TRUE
                  : StatementMarking.FALSE);
      case STATEMENTS ->
          body.answerKey().statementAnswers().stream()
              .filter(StatementAnswer::statementIsTrue)
              .map(StatementAnswer::statementId)
              .toList();
      default -> List.of();
    };
  }

  private static String accepted(final MistakeKind kind, final QuestionBody body) {
    return kind == MistakeKind.FILL_BLANK
        ? body.answerKey().acceptedAnswers().stream().findFirst().orElse(null)
        : null;
  }
}
