package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/**
 * One line of a leaderboard; {@code earned} is what the question just closed added, 0 on the final
 * board.
 */
public record LiveStanding(
    @NotNull String playerId,
    @NotNull String name,
    @NotNull int points,
    @NotNull int rank,
    @NotNull int earned,
    Integer previousRank) {}
