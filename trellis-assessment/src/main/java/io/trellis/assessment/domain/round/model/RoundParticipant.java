package io.trellis.assessment.domain.round.model;

import io.trellis.assessment.api.dto.RoundSeatEntry;
import java.time.Instant;

/** A seat the round keeps something about: a start, a restriction or an alias. */
public record RoundParticipant(
    Taker taker,
    RoundSeatEntry entry,
    String alias,
    Instant restrictedAt,
    Instant invalidatedAt,
    Instant startedAt) {

  /** A student of the round's audience it keeps nothing about yet. */
  public static RoundParticipant of(final Taker taker) {
    return new RoundParticipant(taker, RoundSeatEntry.AUDIENCE, null, null, null, null);
  }

  /** Whether the teacher restricted the seat or voided its papers. */
  public boolean barred() {
    return restrictedAt != null || invalidatedAt != null;
  }

  public RoundParticipant withRestrictedAt(final Instant at) {
    return new RoundParticipant(taker, entry, alias, at, invalidatedAt, startedAt);
  }

  public RoundParticipant withAlias(final String next) {
    return new RoundParticipant(taker, entry, next, restrictedAt, invalidatedAt, startedAt);
  }
}
