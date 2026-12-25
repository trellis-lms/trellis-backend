package io.trellis.learningcontent.application.videolesson.port;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;

/** Totals over the lesson cards of a class. No method answers for a single student. */
public interface ClassCardQueries {
  /**
   * The cards of lessons given to the class by {@code now}, held by the given students.
   *
   * @param activeSince an answer at or after this makes its student active
   * @param retentionDays study days of each learner's retention, today included
   */
  Totals totals(
      long classId,
      Collection<Long> studentIds,
      Instant now,
      Instant activeSince,
      int retentionDays);

  /**
   * @param reviewers students with a retention of their own
   * @param retention mean of their retention, 0 to 1; null without reviewers
   */
  record Totals(
      int students, int cardsDue, int activeStudents, int reviewers, BigDecimal retention) {}
}
