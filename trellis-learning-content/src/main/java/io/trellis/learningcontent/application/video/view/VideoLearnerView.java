package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** Profile and spaced-repetition settings of the signed-in video learner. */
public record VideoLearnerView(
    @NotNull String learnerId,
    @NotNull String timeZone,
    @NotNull int dailyNewLimit,
    @NotNull int dailyReviewLimit) {}
