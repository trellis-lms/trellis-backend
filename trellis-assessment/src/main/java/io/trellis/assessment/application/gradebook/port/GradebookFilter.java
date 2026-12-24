package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.api.dto.GradebookStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * What the rows are narrowed to; a null part narrows nothing.
 *
 * @param minScore out of 10, inclusive
 * @param maxScore out of 10, inclusive
 * @param handedInFrom inclusive
 * @param handedInTo exclusive
 */
public record GradebookFilter(
    Long classId,
    Long roundId,
    GradebookStatus status,
    BigDecimal minScore,
    BigDecimal maxScore,
    Instant handedInFrom,
    Instant handedInTo) {}
