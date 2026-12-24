package io.trellis.platform.media.application.support;

import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import io.trellis.platform.media.error.MediaErrors;
import java.util.Optional;

/** Who owns what the caller uploads, and how a wire id is read. */
public final class MediaCallers {
  private MediaCallers() {}

  public static Long ownerId(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(MediaErrors::ownerRequired);
  }

  /** Empty for a text that is not an id, which callers report as "not found". */
  public static Optional<Long> parseId(final String id) {
    try {
      return Optional.of(EntityIds.parse(id));
    } catch (IllegalArgumentException notADecimalId) {
      return Optional.empty();
    }
  }
}
