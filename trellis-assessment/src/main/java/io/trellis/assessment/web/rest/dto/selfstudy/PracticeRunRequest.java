package io.trellis.assessment.web.rest.dto.selfstudy;

import io.trellis.assessment.application.selfstudy.validation.PracticeRunCommand;
import io.trellis.assessment.domain.selfstudy.model.PracticeOutcome;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record PracticeRunRequest(
    @NotNull String clientRunId,
    Integer score,
    @NotNull List<@NotNull @Valid PracticeOutcomeRequest> outcomes,
    Instant practisedAt) {

  public record PracticeOutcomeRequest(@NotNull String questionId, @NotNull Boolean isKnown) {}

  public PracticeRunCommand toCommand() {
    return new PracticeRunCommand(
        clientRunId,
        score,
        outcomes.stream()
            .map(outcome -> new PracticeOutcome(outcome.questionId(), outcome.isKnown()))
            .toList(),
        practisedAt);
  }
}
