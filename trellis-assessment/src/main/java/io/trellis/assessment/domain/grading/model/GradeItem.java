package io.trellis.assessment.domain.grading.model;

import java.math.BigDecimal;

/**
 * What one question of a grade earned.
 *
 * @param points null while it waits for the teacher
 */
public record GradeItem(Long questionRevisionId, BigDecimal points, BigDecimal maxPoints) {
  public boolean pending() {
    return points == null;
  }
}
