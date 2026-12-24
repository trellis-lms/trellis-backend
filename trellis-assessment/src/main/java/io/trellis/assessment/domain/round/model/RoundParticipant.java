package io.trellis.assessment.domain.round.model;

import java.time.Instant;

/** A student the round keeps something about: a start, a restriction or an alias. */
public record RoundParticipant(
    Long studentId, String alias, Instant restrictedAt, Instant invalidatedAt, Instant startedAt) {

  public RoundParticipant withRestrictedAt(final Instant at) {
    return new RoundParticipant(studentId, alias, at, invalidatedAt, startedAt);
  }

  public RoundParticipant withAlias(final String next) {
    return new RoundParticipant(studentId, next, restrictedAt, invalidatedAt, startedAt);
  }
}
