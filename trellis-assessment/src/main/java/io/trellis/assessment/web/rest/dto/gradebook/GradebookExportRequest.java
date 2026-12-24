package io.trellis.assessment.web.rest.dto.gradebook;

import io.trellis.assessment.api.dto.GradebookStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** The filters of the list, all optional. */
public record GradebookExportRequest(
    String q,
    String classId,
    String roundId,
    GradebookStatus status,
    BigDecimal minScore,
    BigDecimal maxScore,
    Instant handedInFrom,
    Instant handedInTo) {}
