package io.trellis.assessment.application.livechallenge.view;

import jakarta.validation.constraints.NotNull;

/**
 * A room in a student's list.
 *
 * @param mine only for someone who had a seat
 */
public record MyLiveChallengeItemView(
    @NotNull LiveChallengeHeadView challenge, MyLiveStandingView mine) {}
