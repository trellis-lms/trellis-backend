package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;

/** An option or statement to choose, without saying whether it is right. */
public record ReviewGameOptionView(@NotNull String id, @NotNull String text) {}
