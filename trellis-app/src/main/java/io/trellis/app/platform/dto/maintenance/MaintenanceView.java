package io.trellis.app.platform.dto.maintenance;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** What visitors and the admin screen read; deliberately without who last edited it. */
public record MaintenanceView(
    @NotNull boolean enabled,
    @NotNull String title,
    @NotNull String message,
    @NotNull long version,
    @NotNull Instant updatedAt) {}
