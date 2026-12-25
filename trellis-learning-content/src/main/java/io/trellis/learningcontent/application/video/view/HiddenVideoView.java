package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A video an admin took off the public list, with the reason given. */
public record HiddenVideoView(
    @NotNull String videoId,
    String title,
    String channelName,
    String reason,
    @NotNull Instant hiddenAt,
    @NotNull int learners) {}
