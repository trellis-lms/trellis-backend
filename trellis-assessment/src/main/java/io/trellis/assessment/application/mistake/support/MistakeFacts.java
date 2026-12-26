package io.trellis.assessment.application.mistake.support;

import io.trellis.assessment.api.dto.MistakeKind;
import io.trellis.assessment.api.dto.QuestionType;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import io.trellis.assessment.domain.mistake.model.MistakeAnswer;
import io.trellis.assessment.domain.question.model.QuestionBody;
import java.util.List;
import java.util.Optional;

/** How exam questions and answers read in the notebook. */
final class MistakeFacts {
  private MistakeFacts() {}

  /** Empty for a question the notebook never takes: an essay, or one with nothing to mark by. */
  static Optional<MistakeKind> kindOf(final QuestionBody body) {
    if (body == null || body.type() == null || body.type() == QuestionType.ESSAY) {
      return Optional.empty();
    }
    return switch (body.type()) {
      case SINGLE_CHOICE -> Optional.of(MistakeKind.SINGLE);
      case MULTIPLE_CHOICE -> Optional.of(MistakeKind.MULTIPLE);
      case TRUE_FALSE -> Optional.of(MistakeKind.TRUE_FALSE);
      case TRUE_FALSE_GROUP -> Optional.of(MistakeKind.STATEMENTS);
      case SHORT_ANSWER ->
          body.answerKey().acceptedAnswers().isEmpty()
              ? Optional.empty()
              : Optional.of(MistakeKind.FILL_BLANK);
      case PAIR -> Optional.of(MistakeKind.MATCHING);
      case ORDERING -> Optional.of(MistakeKind.ORDERING);
      case ESSAY -> Optional.empty();
    };
  }

  /** Null for a question left empty, or of a kind that is not asked again. */
  static MistakeAnswer answerOf(final MistakeKind kind, final AnswerResponse response) {
    if (response == null || !response.answered()) {
      return null;
    }
    return switch (kind) {
      case SINGLE, MULTIPLE -> options(response.optionIds());
      case TRUE_FALSE ->
          response.value() == null ? null : options(List.of(response.value().toString()));
      case STATEMENTS ->
          response.statementAnswers() == null
              ? null
              : options(
                  response.statementAnswers().stream()
                      .filter(AnswerResponse.StatementValue::value)
                      .map(AnswerResponse.StatementValue::statementId)
                      .toList());
      case FILL_BLANK ->
          response.text() == null || response.text().isBlank()
              ? null
              : new MistakeAnswer(null, response.text());
      default -> null;
    };
  }

  private static MistakeAnswer options(final List<String> ids) {
    return ids == null ? null : new MistakeAnswer(List.copyOf(ids), null);
  }
}
