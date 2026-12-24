package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** What a student may read about an exam given to them before taking it: no question, no key. */
public record ExamAssignmentDetail(
    @NotNull AssignmentItem item,
    @NotNull RoundMode mode,
    Integer durationMinutes,
    Integer maxAttempts,
    @NotNull RoundLatePolicy latePolicy,
    boolean requireFullScreen,
    Integer leaveLimit,
    int questionCount,
    @NotNull BigDecimal totalPoints,
    @NotNull RichDocument instructions,
    @NotNull RichDocument notice,
    String paperHeader) {}
