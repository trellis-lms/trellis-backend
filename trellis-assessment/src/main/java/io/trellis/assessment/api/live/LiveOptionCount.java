package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** How many players chose one option. */
public record LiveOptionCount(@NotNull String id, @NotNull int count) {}
