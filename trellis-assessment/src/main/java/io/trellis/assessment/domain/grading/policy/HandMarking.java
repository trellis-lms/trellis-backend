package io.trellis.assessment.domain.grading.policy;

import io.trellis.assessment.domain.grading.model.GradeItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** The rules of a score given by hand. */
public final class HandMarking {
  public static final int MAX_FEEDBACK = 2000;

  private static final int POINT_DECIMALS = 2;

  private HandMarking() {}

  /** From 0 to the question's maximum with at most two decimals; more is refused, never rounded. */
  public static boolean fits(final BigDecimal points, final BigDecimal maximum) {
    return points.signum() >= 0
        && points.compareTo(maximum) <= 0
        && points.stripTrailingZeros().scale() <= POINT_DECIMALS;
  }

  /** Null for no comment. */
  public static String comment(final String feedback) {
    return feedback == null || feedback.isBlank() ? null : feedback.strip();
  }

  public static boolean same(final GradeItem before, final GradeItem after) {
    final boolean samePoints =
        before.points() == null
            ? after.points() == null
            : after.points() != null && before.points().compareTo(after.points()) == 0;
    return samePoints && Objects.equals(before.feedback(), after.feedback());
  }

  /**
   * A question that already had points and now has others, or another comment, needs a reason; a
   * first score does not.
   *
   * @param before the current items
   * @param after the same questions in the same order
   */
  public static boolean needsReason(final List<GradeItem> before, final List<GradeItem> after) {
    for (int i = 0; i < before.size(); i++) {
      if (!before.get(i).pending() && !same(before.get(i), after.get(i))) {
        return true;
      }
    }
    return false;
  }
}
