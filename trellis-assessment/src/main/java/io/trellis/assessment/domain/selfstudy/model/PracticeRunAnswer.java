package io.trellis.assessment.domain.selfstudy.model;

import java.util.List;

/** One answer of a run as the server marked it. */
public record PracticeRunAnswer(
    String questionId,
    String statementId,
    List<String> choiceIds,
    String typed,
    MockMark mark,
    boolean known) {
  public PracticeRunAnswer {
    choiceIds = choiceIds == null ? List.of() : List.copyOf(choiceIds);
  }
}
