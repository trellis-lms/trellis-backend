package io.trellis.assessment.domain.grading.model;

import io.trellis.assessment.domain.round.model.RoundReleaseRules;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One release of a grade to its student, never changed. It keeps the round's rules as they were, so
 * a later change of policy stays hidden until the next release.
 *
 * @param releasedBy null for a release made as the paper was handed in
 */
public record ExamRelease(
    Long id,
    Long attemptId,
    int number,
    Long gradeId,
    RoundReleaseRules rules,
    BigDecimal threshold,
    boolean hideIncorrectAnswers,
    Long releasedBy,
    Instant createdAt) {
  public static final int FIRST_NUMBER = 1;
}
