package io.trellis.assessment.domain.selfstudy.model;

import java.util.List;

/**
 * What the learner gave to one question. Null choices and null text mean nothing was given. {@code
 * isKnown} is their own verdict, read only for a question without a key. With a {@code
 * statementId}, the choice is "true" or "false" for that one statement.
 */
public record PracticeReply(
    String questionId, String statementId, List<String> choiceIds, String typed, Boolean isKnown) {
  public PracticeReply {
    choiceIds = choiceIds == null ? null : choiceIds.stream().distinct().toList();
  }
}
