package io.trellis.assessment.domain.reviewgame.model;

import java.util.List;

/**
 * What was given to one question of a released paper. Null choices and null text mean nothing was
 * given. With a {@code statementId}, the choice is "true" or "false" for that one statement.
 */
public record ReviewGameReply(
    String questionId, String statementId, List<String> choiceIds, String typed) {
  public ReviewGameReply {
    choiceIds = choiceIds == null ? null : choiceIds.stream().distinct().toList();
  }
}
