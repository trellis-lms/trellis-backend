package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;

/** An option or statement, and whether it is right or true. */
public record MistakeOptionView(
    @NotNull String id, @NotNull String text, @NotNull boolean correct) {}
