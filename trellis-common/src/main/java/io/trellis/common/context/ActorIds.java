package io.trellis.common.context;

import io.trellis.common.id.EntityIds;
import java.util.Optional;

/**
 * The one place that turns an actor's id into the id of its {@code users} row (ADR 0013). Users and
 * services carry the decimal row id; the system and anonymous actors have no row, and an id that is
 * not a canonical decimal cannot name one, so all of them read as empty.
 */
public final class ActorIds {
  private ActorIds() {}

  public static Optional<Long> userIdOf(final Actor actor) {
    return switch (actor) {
      case Actor.UserActor user -> parse(user.id());
      case Actor.ServiceActor service -> parse(service.id());
      case Actor.SystemActor ignored -> Optional.empty();
      case Actor.AnonymousActor ignored -> Optional.empty();
    };
  }

  private static Optional<Long> parse(final String id) {
    try {
      return Optional.of(EntityIds.parse(id));
    } catch (IllegalArgumentException notADecimalId) {
      return Optional.empty();
    }
  }
}
