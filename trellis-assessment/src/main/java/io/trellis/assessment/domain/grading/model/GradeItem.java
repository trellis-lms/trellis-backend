package io.trellis.assessment.domain.grading.model;

import java.math.BigDecimal;

/**
 * What one question of a grade earned.
 *
 * @param points null while it waits for the teacher
 * @param feedback the teacher's comment, or null
 */
public record GradeItem(
    Long questionRevisionId, BigDecimal points, BigDecimal maxPoints, String feedback) {
  public boolean pending() {
    return points == null;
  }
}
