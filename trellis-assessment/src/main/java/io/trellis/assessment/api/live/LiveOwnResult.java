package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * A player's own outcome; {@code choices}, {@code correct} and {@code earned} are of the last
 * question.
 */
public record LiveOwnResult(
    @NotNull List<String> choices,
    @NotNull boolean correct,
    @NotNull int earned,
    @NotNull int points,
    Integer rank,
    Integer previousRank) {}
