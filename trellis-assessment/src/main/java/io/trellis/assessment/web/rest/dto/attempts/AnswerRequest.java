package io.trellis.assessment.web.rest.dto.attempts;

import io.trellis.assessment.domain.attempt.model.AnswerChange;
import io.trellis.assessment.domain.attempt.model.AnswerResponse;
import java.util.List;

/**
 * @param baseVersion the version the screen was based on, 0 for an unanswered question
 */
public record AnswerRequest(String questionRevisionId, AnswerResponse response, Long baseVersion) {
  public AnswerChange toChange() {
    return new AnswerChange(questionRevisionId, response, baseVersion);
  }

  /** A null entry stays in place, to be reported as a missing one. */
  public static List<AnswerChange> changes(final List<AnswerRequest> answers) {
    return answers == null
        ? List.of()
        : answers.stream()
            .map(answer -> answer == null ? new AnswerChange(null, null, null) : answer.toChange())
            .toList();
  }
}
