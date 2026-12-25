package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;

/**
 * A room as a student reads it.
 *
 * @param result only once it has ended, and only for someone who played
 */
public record MyLiveChallengeView(
    @NotNull LiveChallengeHeadView challenge, MyLiveResultView result) {}
