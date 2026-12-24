package io.trellis.assessment.domain.grading.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The part of a question's points an answer earns, kept as a fraction so it is rounded once. */
public record Share(int earned, int of) {
  public static final Share NONE = new Share(0, 1);
  public static final Share FULL = new Share(1, 1);

  private static final int POINT_DECIMALS = 2;

  public BigDecimal pointsOf(final BigDecimal maximum) {
    return maximum
        .multiply(BigDecimal.valueOf(earned))
        .divide(BigDecimal.valueOf(of), POINT_DECIMALS, RoundingMode.HALF_UP);
  }
}
