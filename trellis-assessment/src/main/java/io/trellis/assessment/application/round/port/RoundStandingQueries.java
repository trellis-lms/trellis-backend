package io.trellis.assessment.application.round.port;

import io.trellis.assessment.domain.round.model.Taker;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

/** Batched reads of what many seats have in many rounds. */
public interface RoundStandingQueries {
  /**
   * The first hand-in of each seat in each round. A paper still running whose deadline is before
   * {@code deadlineBefore} counts as handed in at its deadline.
   */
  List<FirstHandIn> firstHandIns(
      Collection<Long> roundIds, Collection<Taker> takers, Instant deadlineBefore);

  /** The seats the teacher has barred from a round, or whose participation was voided. */
  List<Barred> barred(Collection<Long> roundIds, Collection<Taker> takers);

  record FirstHandIn(Long roundId, Taker taker, Instant handedInAt) {}

  /**
   * @param voided their papers no longer count
   */
  record Barred(Long roundId, Taker taker, boolean voided) {}
}
