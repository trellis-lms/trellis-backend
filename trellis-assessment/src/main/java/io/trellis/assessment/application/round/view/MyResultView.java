package io.trellis.assessment.application.round.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.ResultStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One exam on the student's results: the card shows nothing else.
 *
 * @param attemptId the paper whose result opens: the one the score belongs to, else the last handed
 *     in
 * @param className null for a chosen student or a link seat
 * @param submittedAt when the last paper was handed in
 * @param late that paper was handed in after the due date
 * @param score absent unless a released score is open
 */
public record MyResultView(
    @NotNull String attemptId,
    @NotNull String name,
    @NotNull String examTitle,
    String className,
    @NotNull Instant submittedAt,
    @NotNull boolean late,
    @NotNull ResultStatus resultStatus,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal score,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal maxScore) {}
