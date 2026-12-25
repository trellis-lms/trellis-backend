package io.trellis.learningcontent.application.videolesson.view;

import jakarta.validation.constraints.NotNull;

/**
 * What the roster of an assignment adds up to. The figure of a status is what the roster filtered
 * by it returns, former members included.
 *
 * @param total every row of the roster, former members included
 * @param remindable current students a reminder without a list would reach now; none before the
 *     lesson opens
 */
public record RosterCountsView(
    @NotNull int total,
    @NotNull int formerMembers,
    @NotNull int overdue,
    @NotNull int notStarted,
    @NotNull int started,
    @NotNull int quizMissed,
    @NotNull int completedLate,
    @NotNull int completed,
    @NotNull int remindable) {}
