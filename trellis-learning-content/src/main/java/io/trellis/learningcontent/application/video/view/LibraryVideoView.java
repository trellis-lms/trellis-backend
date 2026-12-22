package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * One video of the learner's library. {@code resumePositionMs} is where the learner stopped; {@code
 * transcriptId} is set once a transcript exists for the video.
 */
public record LibraryVideoView(
    @NotNull String videoId,
    @NotNull String title,
    String channelName,
    Integer durationSeconds,
    String language,
    String transcriptId,
    @NotNull long resumePositionMs,
    @NotNull Instant lastOpenedAt,
    @NotNull long version) {}
