package io.trellis.assessment.web.rest.dto.reviewgame;

import io.trellis.assessment.domain.reviewgame.model.ReviewGameReply;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * {@code choiceIds} are the option ids of the deck; {@code statementId} judges one statement of a
 * true/false group.
 */
public record ReviewGameCheckRequest(
    String statementId, List<@NotNull String> choiceIds, String typed) {

  public ReviewGameReply toReply(final String questionId) {
    return new ReviewGameReply(questionId, statementId, choiceIds, typed);
  }
}
