package io.trellis.app.platform.application.support;

import io.trellis.assessment.api.error.AssessmentErrors;
import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;

/** The account of the caller, for reads of what is theirs. */
public final class MyUserId {
  private MyUserId() {}

  public static Long of(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(AssessmentErrors::ownerRequired);
  }
}
