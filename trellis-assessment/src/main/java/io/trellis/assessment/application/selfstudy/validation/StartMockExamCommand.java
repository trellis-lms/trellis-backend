package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.domain.selfstudy.model.MockSettings;

public record StartMockExamCommand(String clientAttemptId, MockSettings settings) {
  public StartMockExamCommand {
    clientAttemptId = clientAttemptId == null ? "" : clientAttemptId;
  }
}
