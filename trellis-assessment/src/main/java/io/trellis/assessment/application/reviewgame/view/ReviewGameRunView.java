package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param score what the server gave this run
 */
public record ReviewGameRunView(@NotNull int score, @NotNull int bestScore) {}
