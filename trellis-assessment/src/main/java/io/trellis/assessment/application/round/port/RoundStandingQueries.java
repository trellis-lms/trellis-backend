package io.trellis.assessment.application.round.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/** Batched reads of what many students have in many rounds. */
public interface RoundStandingQueries {
  /**
   * The first hand-in of each student in each round. A paper still running whose deadline is before
   * {@code deadlineBefore} counts as handed in at its deadline.
   */
  List<FirstHandIn> firstHandIns(
      Collection<Long> roundIds, Collection<Long> studentIds, Instant deadlineBefore);

  /** The students the teacher has barred from a round, or whose participation was voided. */
  List<Barred> barred(Collection<Long> roundIds, Collection<Long> studentIds);

  record FirstHandIn(Long roundId, Long studentId, Instant handedInAt) {}

  /**
   * @param voided their papers no longer count
   */
  record Barred(Long roundId, Long studentId, boolean voided) {}
}
