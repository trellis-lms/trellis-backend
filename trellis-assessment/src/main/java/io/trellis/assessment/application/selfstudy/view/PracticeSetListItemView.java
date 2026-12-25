package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record PracticeSetListItemView(
    @NotNull String id,
    @NotNull String title,
    @NotNull String subject,
    @NotNull Integer questionCount,
    @NotNull Integer mastered,
    @NotNull Instant updatedAt,
    Instant lastPractisedAt,
    Integer bestScore) {}
