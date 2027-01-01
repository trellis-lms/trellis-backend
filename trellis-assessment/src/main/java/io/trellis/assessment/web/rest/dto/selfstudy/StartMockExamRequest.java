package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.application.selfstudy.validation.StartMockExamCommand;
import io.trellis.assessment.domain.selfstudy.model.MockSettings;
import jakarta.validation.constraints.NotNull;

/**
 * {@code questionCount} null asks them all; {@code timeLimitMinutes} null is untimed; {@code
 * retryOf} asks only what that exam had wrong.
 */
public record StartMockExamRequest(
    @NotNull String clientAttemptId,
    Integer questionCount,
    Integer timeLimitMinutes,
    Boolean shuffle,
    Boolean onlyWrong,
    String retryOf) {

  public StartMockExamCommand toCommand() {
    return new StartMockExamCommand(
        clientAttemptId,
        new MockSettings(
            questionCount,
            timeLimitMinutes,
            Boolean.TRUE.equals(shuffle),
            Boolean.TRUE.equals(onlyWrong),
            retryOf));
  }
}
