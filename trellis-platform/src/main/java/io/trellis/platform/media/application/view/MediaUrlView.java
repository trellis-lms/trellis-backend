package io.trellis.platform.media.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * A short-lived link to a picture's bytes; ask again once {@code expiresAt} has passed. Width and
 * height, when known, let the page reserve the picture's space before it loads.
 */
public record MediaUrlView(
    @NotNull String url, @NotNull Instant expiresAt, Integer width, Integer height) {}
