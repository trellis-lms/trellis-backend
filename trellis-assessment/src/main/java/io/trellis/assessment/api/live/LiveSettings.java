package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** The settings a room runs with. */
public record LiveSettings(
    @NotNull Integer secondsPerQuestion,
    @NotNull Boolean speedPoints,
    @NotNull Boolean showLeaderboard) {}
