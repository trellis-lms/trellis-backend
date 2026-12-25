package io.trellis.assessment.api.live;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A read link to one picture, the same for everybody in the room. */
public record LivePicture(@NotNull String ref, @NotNull String url, @NotNull Instant expiresAt) {}
