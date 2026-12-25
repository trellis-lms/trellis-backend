package io.trellis.assessment.application.selfstudy.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public record PracticeSetView(
    @NotNull String id,
    @NotNull String title,
    @NotNull String subject,
    @NotNull String text,
    @NotNull List<PracticeQuestionView> questions,
    @NotNull Long version,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    Instant lastPractisedAt,
    Integer bestScore) {}
