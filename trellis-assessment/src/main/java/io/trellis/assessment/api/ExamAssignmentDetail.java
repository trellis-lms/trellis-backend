package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.RichDocument;
import io.trellis.assessment.api.dto.RoundLatePolicy;
import io.trellis.assessment.api.dto.RoundMode;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * What a student may read about an exam given to them before taking it: no question, no key.
 *
 * @param releaseAtHandIn a result, or part of it, can open without the teacher releasing it; the
 *     rules and the threshold behind that stay with the teacher
 */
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
    String paperHeader,
    boolean releaseAtHandIn) {}
