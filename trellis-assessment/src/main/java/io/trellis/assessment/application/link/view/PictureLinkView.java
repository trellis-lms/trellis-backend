package io.trellis.assessment.application.link.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A short-lived link to a picture's bytes, shaped as the link a signed-in person gets. */
public record PictureLinkView(
    @NotNull String url, @NotNull Instant expiresAt, Integer width, Integer height) {}
