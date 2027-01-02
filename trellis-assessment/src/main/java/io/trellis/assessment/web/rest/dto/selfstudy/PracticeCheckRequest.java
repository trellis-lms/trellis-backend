package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * {@code choiceIds} are the 1-based positions of the chosen options; with {@code statementId} they
 * are {@code true} or {@code false} for that one statement.
 */
public record PracticeCheckRequest(
    String statementId, List<@NotNull String> choiceIds, String typed) {

  public PracticeReply toReply(final String questionId) {
    return new PracticeReply(questionId, statementId, choiceIds, typed, null);
  }
}
