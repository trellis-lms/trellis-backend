package io.trellis.assessment.application.reviewgame.view;

import jakarta.validation.constraints.NotNull;

/**
 * A round the caller can replay.
 *
 * @param missed questions got wrong among those that can be played
 * @param raceable questions the timed game asks
 * @param partial some questions of the paper keep their key hidden
 */
public record ReviewGameView(
    @NotNull String roundId,
    @NotNull String name,
    @NotNull String className,
    @NotNull boolean formerClass,
    @NotNull int questions,
    @NotNull int missed,
    @NotNull int raceable,
    @NotNull boolean partial,
    Integer bestScore) {}
