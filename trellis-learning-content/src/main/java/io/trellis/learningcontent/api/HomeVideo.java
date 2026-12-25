package io.trellis.learningcontent.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A video of the learner's library; {@code resumePositionMs} is where they stopped. */
public record HomeVideo(
    @NotNull String videoId,
    @NotNull String title,
    String channelName,
    Integer durationSeconds,
    String language,
    String transcriptId,
    long resumePositionMs,
    @NotNull Instant lastOpenedAt) {}
