/*
 * Ported from ts-fsrs 6.0.1 (https://github.com/open-spaced-repetition/ts-fsrs), MIT License,
 * Copyright (c) 2026 Open Spaced Repetition. See NOTICE.txt.
 */
package io.trellis.learningcontent.domain.review.fsrs;

/**
 * The FSRS-6 memory model of {@code ts-fsrs/dist/fsrs-6-*.mjs}, line for line. The operations run
 * in the same order as the JavaScript, and {@link StrictMath} is fdlibm like V8's, so the results
 * agree to the last rounding step the model takes ({@code roundTo(x, 8)}).
 */
final class FsrsModel {
  private static final double[] W = FsrsParameters.WEIGHTS;
  private static final int ROUND_DECIMALS = 8;
  private static final double RETENTION_OF_FACTOR = 0.9;
  private static final int GRADE_HARD = 2;
  private static final int GRADE_GOOD = 3;
  private static final int GRADE_EASY = 4;
  private static final int GRADE_AGAIN = 1;
  private static final double DIFFICULTY_SPAN = 9;
  private static final double DIFFICULTY_CEILING = 10;
  private static final double RECALL_BASE = 11;

  private static final double DECAY = -W[20];
  private static final double FACTOR =
      roundTo(StrictMath.exp(StrictMath.pow(DECAY, -1) * StrictMath.log(RETENTION_OF_FACTOR)) - 1);

  private FsrsModel() {}

  /** Stability and difficulty; both zero before the first answer. */
  record MemoryState(double stability, double difficulty) {}

  static double forgettingCurve(final double elapsedDays, final double stability) {
    return roundTo(StrictMath.pow(1 + FACTOR * elapsedDays / stability, DECAY));
  }

  static long nextInterval(final double stability, final double desiredRetention) {
    return Math.max(
        Math.round(stability / FACTOR * (StrictMath.pow(desiredRetention, 1 / DECAY) - 1)), 1);
  }

  static MemoryState nextState(
      final MemoryState memory, final double elapsedDays, final int grade, final double r) {
    final double d = memory.difficulty();
    final double s = memory.stability();
    if (d == 0 && s == 0) {
      return new MemoryState(
          initStability(grade),
          clamp(initDifficulty(grade), FsrsParameters.DIFFICULTY_MIN, DIFFICULTY_CEILING));
    }

    final double nextStability;
    if (elapsedDays == 0) {
      nextStability = nextShortTermStability(s, grade);
    } else if (grade == GRADE_AGAIN) {
      final double afterFail = nextForgetStability(d, s, r);
      final double nextMin = s / StrictMath.exp(W[17] * W[18]);
      nextStability = clamp(roundTo(nextMin), FsrsParameters.STABILITY_MIN, afterFail);
    } else {
      nextStability = nextRecallStability(d, s, r, grade);
    }
    return new MemoryState(nextStability, nextDifficulty(d, grade));
  }

  private static double initStability(final int grade) {
    return clamp(W[grade - 1], FsrsParameters.STABILITY_MIN, FsrsParameters.STABILITY_MAX);
  }

  private static double initDifficulty(final int grade) {
    return roundTo(W[4] - StrictMath.exp((grade - 1) * W[5]) + 1);
  }

  private static double linearDamping(final double deltaD, final double oldD) {
    return roundTo(deltaD * (DIFFICULTY_CEILING - oldD) / DIFFICULTY_SPAN);
  }

  private static double nextDifficulty(final double d, final int grade) {
    final double deltaD = -W[6] * (grade - GRADE_GOOD);
    final double nextD = d + linearDamping(deltaD, d);
    return clamp(
        meanReversion(initDifficulty(GRADE_EASY), nextD),
        FsrsParameters.DIFFICULTY_MIN,
        DIFFICULTY_CEILING);
  }

  private static double meanReversion(final double init, final double current) {
    return roundTo(W[7] * init + (1 - W[7]) * current);
  }

  private static double nextRecallStability(
      final double d, final double s, final double r, final int grade) {
    final double hardPenalty = grade == GRADE_HARD ? W[15] : 1;
    final double easyBound = grade == GRADE_EASY ? W[16] : 1;
    return roundTo(
        clamp(
            s
                * (1
                    + StrictMath.exp(W[8])
                        * (RECALL_BASE - d)
                        * StrictMath.pow(s, -W[9])
                        * (StrictMath.exp((1 - r) * W[10]) - 1)
                        * hardPenalty
                        * easyBound),
            FsrsParameters.STABILITY_MIN,
            FsrsParameters.STABILITY_MAX));
  }

  private static double nextForgetStability(final double d, final double s, final double r) {
    return roundTo(
        clamp(
            W[11]
                * StrictMath.pow(d, -W[12])
                * (StrictMath.pow(s + 1, W[13]) - 1)
                * StrictMath.exp((1 - r) * W[14]),
            FsrsParameters.STABILITY_MIN,
            FsrsParameters.STABILITY_MAX));
  }

  private static double nextShortTermStability(final double s, final int grade) {
    final double sinc =
        StrictMath.pow(s, -W[19]) * StrictMath.exp(W[17] * (grade - GRADE_GOOD + W[18]));
    final double masked = grade >= GRADE_HARD ? Math.max(sinc, 1) : sinc;
    return roundTo(clamp(s * masked, FsrsParameters.STABILITY_MIN, FsrsParameters.STABILITY_MAX));
  }

  static double clamp(final double value, final double min, final double max) {
    return Math.min(Math.max(value, min), max);
  }

  // JavaScript's Math.round and Java's agree: round half up, also for negative values.
  static double roundTo(final double value) {
    final double factor = StrictMath.pow(10, ROUND_DECIMALS);
    return Math.round(value * factor) / factor;
  }
}
