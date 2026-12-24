package io.trellis.assessment.domain.grading.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One marking of a paper, never changed; the highest number is the current one.
 *
 * @param score the sum of the marked questions
 * @param pendingCount the questions still waiting for the teacher
 * @param gradedBy null for the automatic marking
 */
public record ExamGrade(
    Long id,
    Long attemptId,
    int number,
    BigDecimal score,
    BigDecimal maxScore,
    int pendingCount,
    Long gradedBy,
    String reason,
    Instant createdAt) {
  public static final int FIRST_NUMBER = 1;
}
