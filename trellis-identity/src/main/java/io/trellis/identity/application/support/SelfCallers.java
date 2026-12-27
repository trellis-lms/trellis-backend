package io.trellis.identity.application.support;

import io.trellis.common.context.Actor;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.common.error.UnauthenticatedException;

/** Resolves the {@code users} row id of a caller acting on their own data. */
public final class SelfCallers {
  private SelfCallers() {}

  /**
   * @throws UnauthenticatedException for an anonymous caller
   * @throws ForbiddenException for an actor that has no {@code users} row, such as the system
   */
  public static Long userIdOf(final RequestContext ctx) {
    if (ctx.actor() instanceof Actor.AnonymousActor) {
      throw new UnauthenticatedException();
    }
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(ForbiddenException::new);
  }
}
