package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record PracticeRunView(
    @NotNull String clientRunId,
    @NotNull String practiceSetId,
    Integer score,
    @NotNull List<PracticeOutcomeView> outcomes,
    @NotNull Instant practisedAt) {}
