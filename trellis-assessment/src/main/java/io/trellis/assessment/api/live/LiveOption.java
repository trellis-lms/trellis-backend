package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** One choice of a question; true/false has none, its choices are true and false. */
public record LiveOption(@NotNull String id, String text) {}
