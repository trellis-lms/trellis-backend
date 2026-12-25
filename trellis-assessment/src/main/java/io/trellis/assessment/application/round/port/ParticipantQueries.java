package io.trellis.assessment.application.round.port;

import io.trellis.assessment.domain.round.model.Taker;
import io.trellis.common.page.CursorPage;
import java.util.Set;

/**
 * Filters, orders and cuts the seats of a round in the database. A seat's status and paper status
 * are decided as the participant view decides them.
 */
public interface ParticipantQueries {
  /** By sort name, then seat key. */
  CursorPage<Taker> page(ParticipantScope scope, ParticipantFilter filter, String after, int limit);

  Set<Taker> matching(ParticipantScope scope, ParticipantFilter filter);

  int count(ParticipantScope scope, ParticipantFilter filter);
}
