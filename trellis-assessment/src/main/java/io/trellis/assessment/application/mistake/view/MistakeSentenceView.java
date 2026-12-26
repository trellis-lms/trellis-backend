package io.trellis.assessment.application.mistake.view;

import jakarta.validation.constraints.NotNull;

/** A sentence of a video and where it is heard. */
public record MistakeSentenceView(
    @NotNull String text,
    String translation,
    @NotNull String videoId,
    @NotNull String videoTitle,
    @NotNull String language,
    String transcriptId,
    @NotNull long startMs,
    @NotNull long endMs) {}
