package io.trellis.assessment.application.gradebook.port;

import io.trellis.assessment.api.dto.HandInStatus;
import io.trellis.assessment.api.dto.PaperStatus;
import io.trellis.assessment.api.dto.RoundSeatEntry;
import io.trellis.assessment.domain.round.model.Taker;
import java.math.BigDecimal;
import java.time.Instant;

/** One seat in one round, as the statement reads it. */
public record GradebookRow(
    Taker taker,
    RoundSeatEntry entry,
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
