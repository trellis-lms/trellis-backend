package io.trellis.assessment.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record ItemSetSummaryView(
    @NotNull String id,
    @NotNull String title,
    String description,
    String tag,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt) {}
