package io.trellis.platform.media.application.view;

import jakarta.validation.constraints.NotNull;

/** A stored picture: its real type, size in bytes and, when the header said, width and height. */
public record MediaView(
    @NotNull String id,
    @NotNull String contentType,
    long sizeBytes,
    Integer width,
    Integer height) {}
