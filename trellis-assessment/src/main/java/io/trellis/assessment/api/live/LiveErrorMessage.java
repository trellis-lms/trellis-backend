package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;

/** {@code error}: a message the server could not act on. */
public record LiveErrorMessage(@NotNull String code) {}
