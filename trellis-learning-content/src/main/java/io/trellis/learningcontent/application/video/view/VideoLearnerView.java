package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/** Profile of the signed-in video learner. Review settings live under {@code /api/review}. */
public record VideoLearnerView(@NotNull String learnerId, @NotNull String timeZone) {}
