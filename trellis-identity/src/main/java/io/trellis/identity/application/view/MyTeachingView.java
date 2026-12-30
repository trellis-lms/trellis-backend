package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;

/** The caller's own teaching status. */
public record MyTeachingView(@NotNull TeachingStatus status) {}
