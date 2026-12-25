package io.trellis.assessment.api;

import io.trellis.assessment.api.dto.AssignmentKind;
import java.time.Instant;
import java.util.Comparator;

/**
 * Where a line stands in a student's to-do list, which every feed orders by: the date the student
 * plans around, then the kind, then the id.
 *
 * @param plannedAt the due date, else the closing time, else the opening time, else {@link
 *     #UNPLANNED}
 */
public record AssignmentPlace(Instant plannedAt, AssignmentKind kind, long id) {
  /** Stands for no date at all, which goes after every date. */
  public static final Instant UNPLANNED = Instant.parse("9999-12-31T00:00:00Z");

  /** The kinds compare by name, as the database compares them. */
  public static final Comparator<AssignmentPlace> ORDER =
      Comparator.comparing(AssignmentPlace::plannedAt)
          .thenComparing(place -> place.kind().name())
          .thenComparingLong(AssignmentPlace::id);
}
