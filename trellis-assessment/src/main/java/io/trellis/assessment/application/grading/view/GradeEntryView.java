package io.trellis.assessment.application.grading.view;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * @param automatic marked as the paper was handed in, by no person
 * @param gradedByName who gave it, or null
 * @param reason why it changed, or null
 */
public record GradeEntryView(
    int number,
    @NotNull Instant gradedAt,
    boolean automatic,
    String gradedByName,
    @NotNull BigDecimal score,
    @NotNull BigDecimal maxScore,
    int pendingCount,
    String reason) {}
