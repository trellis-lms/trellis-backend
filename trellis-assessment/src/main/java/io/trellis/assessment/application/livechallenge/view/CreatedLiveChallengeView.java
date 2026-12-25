package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param skippedCount questions of the exam the challenge leaves out, by type or past the limit
 */
public record CreatedLiveChallengeView(
    @NotNull String id, @NotNull Integer questionCount, @NotNull Integer skippedCount) {}
