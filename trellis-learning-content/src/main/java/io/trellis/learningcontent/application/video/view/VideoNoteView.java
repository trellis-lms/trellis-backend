package io.trellis.learningcontent.application.video.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A note anchored at {@code atMs} of a video; {@code version} is its ETag. */
public record VideoNoteView(
    @NotNull String id,
    @NotNull String videoId,
    @NotNull long atMs,
    @NotNull String body,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    @NotNull long version) {}
