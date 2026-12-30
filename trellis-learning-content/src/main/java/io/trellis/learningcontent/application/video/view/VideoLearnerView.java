package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;

/**
 * Profile of the signed-in video learner. Review settings live under {@code /api/review}.
 *
 * @param serverTranslation whether the server can translate a transcript now, so a screen can say
 *     so before a person asks
 */
public record VideoLearnerView(
    @NotNull String learnerId, @NotNull String timeZone, @NotNull boolean serverTranslation) {}
