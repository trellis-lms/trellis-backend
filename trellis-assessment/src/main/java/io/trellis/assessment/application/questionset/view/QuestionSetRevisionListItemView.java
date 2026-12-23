package io.trellis.assessment.application.questionset.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record QuestionSetRevisionListItemView(
    int revision,
    @NotNull String title,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    @NotNull Instant savedAt) {}
