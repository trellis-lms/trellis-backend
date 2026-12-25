package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;

/**
 * The student's own line in a list of rooms.
 *
 * @param rank once the room finished, and only for someone the teacher did not remove
 */
public record MyLiveStandingView(Integer rank, @NotNull Integer points) {}
