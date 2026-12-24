package io.trellis.learningcontent.application.review.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** One sentence a word card was met in. */
public record CardSourceView(
    @NotNull String id,
    @NotNull String sentence,
    @NotNull String videoId,
    String transcriptId,
    @NotNull long startMs,
    @NotNull long endMs,
    @NotNull Instant createdAt) {}
