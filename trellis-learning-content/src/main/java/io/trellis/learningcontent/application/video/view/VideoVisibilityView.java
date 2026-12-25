package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Whether a video is kept off the public list. */
public record VideoVisibilityView(
    @NotNull String videoId, @NotNull boolean hidden, String reason, @NotNull Instant changedAt) {}
