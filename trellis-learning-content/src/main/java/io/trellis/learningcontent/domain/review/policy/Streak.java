package io.trellis.learningcontent.domain.review.policy;

import java.time.LocalDate;
import java.util.Set;

/**
 * Study days in a row, counted back from today, or from yesterday while today has none yet. Read
 * from the answers each time, so taking an answer back takes its day back too.
 */
public final class Streak {
  public static final int MAX_DAYS = 400;

  private Streak() {}

  /** The oldest study day a count ending {@code today} can reach. */
  public static LocalDate oldestDayCounted(final LocalDate today) {
    return today.minusDays(MAX_DAYS);
  }

  public static int of(final Set<LocalDate> studyDays, final LocalDate today) {
    LocalDate day = studyDays.contains(today) ? today : today.minusDays(1);
    int length = 0;
    while (length < MAX_DAYS && studyDays.contains(day)) {
      length++;
      day = day.minusDays(1);
    }
    return length;
  }
}
