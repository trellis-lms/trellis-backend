package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;

/**
 * A room as its teacher reads it.
 *
 * @param results only once it has ended
 */
public record LiveChallengeView(
    @NotNull LiveChallengeHeadView challenge, LiveResultsView results) {}
