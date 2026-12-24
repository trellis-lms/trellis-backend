package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;

/** The video a sentence card was taken from. */
public record CardSentenceView(
    @NotNull String videoId,
    String transcriptId,
    @NotNull long startMs,
    @NotNull long endMs,
    @NotNull String videoTitle,
    @NotNull boolean spokenInVideo) {}
