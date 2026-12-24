package io.trellis.learningcontent.domain.review.policy;

import java.time.Duration;

/** Minutes of review as the home and the calendar show them; any study is at least one. */
public final class StudyMinutes {
  private static final long MILLIS_PER_MINUTE = Duration.ofMinutes(1).toMillis();

  private StudyMinutes() {}

  /**
   * The minutes a day's answers took, to the nearest one.
   *
   * @param durationMs the durations of one or more answers added up
   */
  public static int spent(final long durationMs) {
    return (int) Math.max(1, Math.round((double) durationMs / MILLIS_PER_MINUTE));
  }

  /**
   * How long {@code cards} cards will take: at least one minute, none for no cards.
   *
   * @param medianAnswerMs the learner's median time per answer, null before there is history
   */
  public static int expected(final int cards, final Double medianAnswerMs) {
    if (cards == 0) {
      return 0;
    }
    final double perCard =
        medianAnswerMs == null ? ReviewLimits.DEFAULT_ANSWER_TIME.toMillis() : medianAnswerMs;
    return Math.max(1, (int) Math.ceil(cards * perCard / MILLIS_PER_MINUTE));
  }
}
