package io.trellis.assessment.domain.livechallenge.policy;

/** Points of an answer: Kahoot's published formula, {@code 1000 x (1 - (time / limit) / 2)}. */
public final class LiveScoring {
  public static final int FULL_POINTS = 1000;

  private LiveScoring() {}

  /**
   * @param timeMillis from the opening to the arrival of the answer; counted as at most the limit
   */
  public static int points(
      final boolean correct,
      final long timeMillis,
      final long limitMillis,
      final boolean speedPoints) {
    if (!correct) {
      return 0;
    }
    if (!speedPoints) {
      return FULL_POINTS;
    }
    final double used = (double) Math.clamp(timeMillis, 0, limitMillis) / limitMillis;
    return (int) Math.round(FULL_POINTS * (1 - used / 2));
  }
}
