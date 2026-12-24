package io.trellis.assessment.domain.attempt.model;

import java.util.List;

/**
 * What a student answered one question with. Which part is used depends on the question type; the
 * others are null, and all null is a cleared answer.
 */
public record AnswerResponse(
    List<String> optionIds,
    Boolean value,
    List<StatementValue> statementAnswers,
    String text,
    List<PairChoice> pairs,
    List<String> orderedIds) {

  /** One statement of a true/false group; a statement left out is not answered. */
  public record StatementValue(String statementId, boolean value) {}

  /** One left entry matched to a right one. */
  public record PairChoice(String leftId, String rightId) {}

  public boolean answered() {
    return value != null
        || hasEntries(optionIds)
        || hasEntries(statementAnswers)
        || hasEntries(pairs)
        || hasEntries(orderedIds)
        || (text != null && !text.isBlank());
  }

  private static boolean hasEntries(final List<?> entries) {
    return entries != null && !entries.isEmpty();
  }
}
