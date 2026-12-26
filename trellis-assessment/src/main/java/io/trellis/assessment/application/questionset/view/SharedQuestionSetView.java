package io.trellis.assessment.application.questionset.view;

import io.trellis.assessment.api.dto.AccessPath;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** One line of the exams shared with the caller. */
public record SharedQuestionSetView(
    @NotNull String id,
    @NotNull String title,
    String subject,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    String ownerName,
    @NotNull Instant sharedAt,
    @NotNull Instant updatedAt,
    @NotNull List<AccessPath> accessPaths) {}
