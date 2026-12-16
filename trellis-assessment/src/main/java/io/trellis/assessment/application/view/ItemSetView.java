package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * An item set without its items. {@code version} is the ETag of the set and of everything in it.
 */
public record ItemSetView(
    @NotNull String id,
    @NotNull String title,
    String description,
    String tag,
    long version,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
