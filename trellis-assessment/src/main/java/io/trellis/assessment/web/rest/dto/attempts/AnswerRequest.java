package io.trellis.assessment.web.rest.dto.attempts;

import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;

/**
 * @param baseVersion the version the screen was based on, 0 for an unanswered question
 */
public record AnswerRequest(String questionRevisionId, AnswerResponse response, Long baseVersion) {
  public AnswerChange toChange() {
    return new AnswerChange(questionRevisionId, response, baseVersion);
  }
}
