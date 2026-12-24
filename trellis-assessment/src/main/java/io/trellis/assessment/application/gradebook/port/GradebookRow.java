package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.api.dto.HandInStatus;
import io.trellis.assessment.api.dto.PaperStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** One student in one round, as the statement reads it. */
public record GradebookRow(
    Long studentId,
    Long classId,
    Long roundId,
    String roundName,
    Instant givenAt,
    Instant dueAt,
    HandInStatus handInStatus,
    Instant handedInAt,
    PaperStatus markingStatus,
    BigDecimal score,
    BigDecimal maxScore,
    BigDecimal scoreOutOfTen,
    Long attemptId) {}
