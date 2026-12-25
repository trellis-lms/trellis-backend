package io.trellis.assessment.domain.round.model;

import java.time.Instant;

/** A seat the round keeps something about: a start, a restriction or an alias. */
public record RoundParticipant(
    Taker taker, String alias, Instant restrictedAt, Instant invalidatedAt, Instant startedAt) {

  public RoundParticipant withRestrictedAt(final Instant at) {
    return new RoundParticipant(taker, alias, at, invalidatedAt, startedAt);
  }

  public RoundParticipant withAlias(final String next) {
    return new RoundParticipant(taker, next, restrictedAt, invalidatedAt, startedAt);
  }
}
