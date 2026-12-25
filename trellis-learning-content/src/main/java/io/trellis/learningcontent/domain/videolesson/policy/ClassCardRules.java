package io.trellis.learningcontent.domain.videolesson.policy;

import io.trellis.learningcontent.domain.videolesson.value.RetentionBucket;
import java.math.BigDecimal;

/** What a teacher may be told about the flashcards of a class. */
public final class ClassCardRules {
  /** A figure over fewer students would be a figure about one of them. */
  public static final int MIN_STUDENTS = 3;

  /** A student who reviewed a card in this many days counts as active. */
  public static final int ACTIVE_DAYS = 7;

  private static final BigDecimal FAIR_FROM = new BigDecimal("0.70");
  private static final BigDecimal GOOD_FROM = new BigDecimal("0.85");

  private ClassCardRules() {}

  public static boolean tooSmall(final int students) {
    return students < MIN_STUDENTS;
  }

  /**
   * @param average mean of the students' retention, 0 to 1
   * @param reviewers students the mean is taken over
   * @return null when too few students have a retention of their own
   */
  public static RetentionBucket retentionOf(final BigDecimal average, final int reviewers) {
    if (tooSmall(reviewers)) {
      return null;
    }
    if (average.compareTo(FAIR_FROM) < 0) {
      return RetentionBucket.LOW;
    }
    return average.compareTo(GOOD_FROM) < 0 ? RetentionBucket.FAIR : RetentionBucket.GOOD;
  }
}
