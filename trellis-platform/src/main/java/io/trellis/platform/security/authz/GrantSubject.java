package io.trellis.platform.security.authz;

import io.trellis.common.context.Actor;
import io.trellis.common.context.ActorIds;
import java.time.Instant;
import java.util.Optional;

/**
 * The holder of a stored grant, at the instant a decision is made: the id of its {@code users} row.
 *
 * <p>Only a user or a service can hold grants: the system actor bypasses authorization, an
 * anonymous caller holds nothing, and an id that is not a user row names nobody, so {@link #of}
 * returns empty for all of them rather than letting an impossible subject reach SQL. Carrying
 * {@code asOf} keeps single-row checks and list queries on the same clock when judging expiry.
 */
public record GrantSubject(Long userId, Instant asOf) {

  public static Optional<GrantSubject> of(Actor actor, Instant asOf) {
    return ActorIds.userIdOf(actor).map(userId -> new GrantSubject(userId, asOf));
  }
}
