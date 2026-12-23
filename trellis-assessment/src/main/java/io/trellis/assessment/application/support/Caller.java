package io.trellis.assessment.application.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.common.id.EntityIds;
import java.util.Optional;

/** Who owns what the caller creates, and how a wire id is read. */
public final class Caller {
  private Caller() {}

  public static Long ownerId(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(AssessmentErrors::ownerRequired);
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
