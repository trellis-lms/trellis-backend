package io.trellis.assessment.domain.question.model;

import java.util.List;

/** The secret half of a question. Which parts are used depends on the type; an essay has none. */
public record AnswerKey(
    List<String> correctOptionIds,
    Boolean correct,
    List<StatementAnswer> statementAnswers,
    List<String> acceptedAnswers,
    List<PairMatch> pairs,
    List<String> order) {
  public AnswerKey {
    correctOptionIds = correctOptionIds == null ? List.of() : List.copyOf(correctOptionIds);
    statementAnswers = statementAnswers == null ? List.of() : List.copyOf(statementAnswers);
    acceptedAnswers =
        acceptedAnswers == null
            ? List.of()
            : acceptedAnswers.stream().map(answer -> answer == null ? "" : answer.strip()).toList();
    pairs = pairs == null ? List.of() : List.copyOf(pairs);
    order = order == null ? List.of() : List.copyOf(order);
  }
}
