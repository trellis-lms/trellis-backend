package io.trellis.assessment.domain.question.model;

import java.util.List;

/**
 * What a learner may see of a question besides its prompt. Which lists are used depends on the
 * type; the others are empty, so two equal questions compare equal.
 */
public record QuestionContent(
    List<ContentEntry> options,
    List<ContentEntry> statements,
    List<ContentEntry> leftEntries,
    List<ContentEntry> rightEntries,
    List<ContentEntry> items) {
  public QuestionContent {
    options = options == null ? List.of() : List.copyOf(options);
    statements = statements == null ? List.of() : List.copyOf(statements);
    leftEntries = leftEntries == null ? List.of() : List.copyOf(leftEntries);
    rightEntries = rightEntries == null ? List.of() : List.copyOf(rightEntries);
    items = items == null ? List.of() : List.copyOf(items);
  }
}
