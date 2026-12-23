package io.trellis.notification.application.inbox.support;

import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;

/**
 * Whose inbox a request works on: the caller's, taken from the actor and never from the request.
 */
public final class InboxOwner {
  private InboxOwner() {}

  public static Long idOf(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(ForbiddenException::new);
  }
}
