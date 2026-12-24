package io.trellis.assessment.application.grading.view;

import io.trellis.assessment.api.dto.PaperStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One paper of the same student in the round.
 *
 * @param counted the paper whose score counts for the student
 */
public record PaperRefView(
    @NotNull String attemptId,
    int number,
    @NotNull Instant handedInAt,
    Integer gradeNumber,
    PaperStatus paperStatus,
    BigDecimal score,
    BigDecimal maxScore,
    boolean counted) {}
