package io.trellis.assessment.application.attempt.view;

import io.trellis.assessment.api.dto.HandInKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** What a student keeps of a handed-in paper; sending it again answers the same. */
public record AttemptReceiptView(
    @NotNull String attemptId,
    @NotNull Instant handedInAt,
    @NotNull HandInKind kind,
    int answeredCount) {}
