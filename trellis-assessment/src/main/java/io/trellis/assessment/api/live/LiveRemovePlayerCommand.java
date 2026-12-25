package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import jakarta.validation.constraints.NotNull;

/** The {@code data} of {@code host.remove_player}. */
public record LiveRemovePlayerCommand(
    @NotNull LiveChallengePhase phase, @NotNull Integer position, @NotNull String playerId) {}
