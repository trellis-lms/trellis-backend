package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record QuestionSetListItemView(
    @NotNull String id,
    @NotNull String bankId,
    int revision,
    @NotNull String title,
    String subject,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    @NotNull Instant updatedAt) {}
