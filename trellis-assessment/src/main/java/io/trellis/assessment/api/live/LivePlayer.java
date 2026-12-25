package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** A player as the teacher sees them in the room. */
public record LivePlayer(
    @NotNull String playerId,
    @NotNull String name,
    @NotNull boolean connected,
    @NotNull int points) {}
