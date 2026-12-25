package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;

public record PracticeOutcomeView(@NotNull String questionId, @NotNull Boolean isKnown) {}
