package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import jakarta.validation.constraints.NotNull;

/** The {@code data} of a host command: the phase and position it was pressed in. */
public record LiveHostCommand(@NotNull LiveChallengePhase phase, @NotNull Integer position) {}
