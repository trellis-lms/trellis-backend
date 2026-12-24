package io.trellis.assessment.application.grading.view;

import io.trellis.assessment.api.dto.LeaveKind;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param returnedAt null when the student did not come back
 */
public record PaperLeaveView(
    @NotNull LeaveKind kind, @NotNull Instant leftAt, Instant returnedAt) {}
