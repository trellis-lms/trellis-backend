package io.trellis.assessment.domain.selfstudy.model;

import java.util.List;

/** What the learner has given to one question so far. */
public record MockAnswer(
    String questionId, List<String> choiceIds, List<Statement> statements, String text) {

  /** One statement of a true/false group; a statement left out is not answered. */
  public record Statement(String choiceId, boolean value) {}

  public MockAnswer {
    choiceIds = choiceIds == null ? List.of() : List.copyOf(choiceIds);
    statements = statements == null ? List.of() : List.copyOf(statements);
    text = text == null ? "" : text;
  }
}
