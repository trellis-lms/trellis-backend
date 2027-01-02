package io.trellis.assessment.domain.grading.policy;

import java.util.List;

/** The points of a timed game: each right answer in a row is worth more, up to a limit. */
public final class RaceScoring {
  private static final int POINTS_PER_ANSWER = 10;
  private static final int COMBO_STEP = 3;
  private static final int MAX_MULTIPLIER = 3;

  private RaceScoring() {}

  /** {@code right} holds the answers in the order given; a miss starts the row over. */
  public static int score(final List<Boolean> right) {
    int score = 0;
    int streak = 0;
    for (final boolean known : right) {
      if (known) {
        score += POINTS_PER_ANSWER * Math.min(MAX_MULTIPLIER, 1 + streak / COMBO_STEP);
        streak++;
      } else {
        streak = 0;
      }
    }
    return score;
  }
}
