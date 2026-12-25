package io.trellis.assessment.api.live;

import io.trellis.assessment.api.dto.LiveChallengePhase;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** {@code room.finished}. */
public record LiveFinishedMessage(
    @NotNull LiveChallengePhase phase,
    @NotNull int playerCount,
    @NotNull List<LiveStanding> leaderboard,
    @NotNull int moreAtLastRank,
    LiveOwnResult you) {}
