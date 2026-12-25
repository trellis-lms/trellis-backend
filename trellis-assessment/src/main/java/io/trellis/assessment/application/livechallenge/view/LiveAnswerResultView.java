package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record LiveAnswerResultView(
    @NotNull Integer position,
    @NotNull List<String> choices,
    @NotNull Boolean correct,
    @NotNull Integer points) {}
