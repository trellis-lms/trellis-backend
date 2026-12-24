package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;

public record RoundClassView(@NotNull String id, @NotNull String name, boolean archived) {}
