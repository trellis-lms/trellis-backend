package io.trellis.classroom.application.support;

import io.trellis.classroom.api.error.ClassroomErrors;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import java.util.Optional;

/** Whose account the caller is, and how a wire id is read. */
public final class Caller {
  private Caller() {}

  public static Long userId(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(ClassroomErrors::accountRequired);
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
