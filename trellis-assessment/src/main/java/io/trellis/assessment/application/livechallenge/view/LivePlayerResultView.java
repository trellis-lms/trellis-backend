package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LivePlayerResultView(
    @NotNull String playerId,
    @NotNull String name,
    @NotNull Integer points,
    @NotNull Integer rank,
    @NotNull Integer correctCount,
    @NotNull List<LiveAnswerResultView> answers) {}
