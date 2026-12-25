package io.trellis.assessment.application.round.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param total every seat of the round
 * @param remindable the students a reminder to everyone would reach now
 * @param releasable the seats whose newest paper is ready to release or changed since its release
 */
public record RoundParticipantCountsView(
    @NotNull int total, @NotNull int remindable, @NotNull int releasable) {}
