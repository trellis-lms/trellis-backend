package io.trellis.assessment.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.trellis.assessment.api.dto.ResultStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One exam on the student's latest results, as the results page shows it.
 *
 * @param attemptId the paper whose result opens
 * @param score absent unless a released score is open
 */
public record HomeResult(
    @NotNull String attemptId,
    @NotNull String name,
    @NotNull String examTitle,
    String className,
    @NotNull Instant submittedAt,
    @NotNull boolean late,
    @NotNull ResultStatus resultStatus,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal score,
    @JsonInclude(JsonInclude.Include.NON_NULL) BigDecimal maxScore) {}
