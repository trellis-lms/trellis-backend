package io.trellis.assessment.api;

import java.util.Collection;
import java.util.Map;

/**
 * Exam rounds for other modules. Every method answers many rounds and students in a fixed number of
 * queries. Nothing is stored: a standing follows the round as it is now.
 */
public interface RoundStandings {
  /** The rounds that exist among the ids, by id. */
  Map<Long, RoundHead> heads(Collection<Long> roundIds);

  /** The standing of every asked student in every asked round, by round id then student id. */
  Map<Long, Map<Long, RoundStanding>> of(Collection<Long> roundIds, Collection<Long> studentIds);
}
