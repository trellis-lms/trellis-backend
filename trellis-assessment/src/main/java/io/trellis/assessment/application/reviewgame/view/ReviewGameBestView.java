package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;

public record ReviewGameBestView(@NotNull int bestScore) {}
