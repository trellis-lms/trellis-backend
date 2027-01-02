package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.api.dto.PracticeRunMode;
import io.trellis.assessment.domain.selfstudy.model.PracticeReply;
import java.time.Instant;
import java.util.List;

/**
 * One practice the client reports.
 *
 * @param practisedAt when it happened; absent means now
 */
public record PracticeRunCommand(
    String clientRunId, PracticeRunMode mode, List<PracticeReply> answers, Instant practisedAt) {
  public PracticeRunCommand {
    clientRunId = clientRunId == null ? "" : clientRunId;
    mode = mode == null ? PracticeRunMode.QUIZ : mode;
    answers = answers == null ? List.of() : List.copyOf(answers);
  }
}
