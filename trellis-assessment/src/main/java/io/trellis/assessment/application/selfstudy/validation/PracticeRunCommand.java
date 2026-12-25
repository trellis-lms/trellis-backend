package io.trellis.assessment.application.selfstudy.validation;

import io.trellis.assessment.domain.selfstudy.model.PracticeOutcome;
import java.time.Instant;
import java.util.List;

/**
 * One practice the client reports.
 *
 * @param practisedAt when it happened; absent means now
 */
public record PracticeRunCommand(
    String clientRunId, Integer score, List<PracticeOutcome> outcomes, Instant practisedAt) {
  public PracticeRunCommand {
    clientRunId = clientRunId == null ? "" : clientRunId;
    outcomes = outcomes == null ? List.of() : List.copyOf(outcomes);
  }
}
