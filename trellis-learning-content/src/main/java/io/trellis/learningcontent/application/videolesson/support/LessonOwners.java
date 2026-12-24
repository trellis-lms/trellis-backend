package io.trellis.learningcontent.application.videolesson.support;

import io.trellis.common.context.ActorIds;
import io.trellis.common.context.RequestContext;
import io.trellis.learningcontent.api.error.VideoLessonErrors;

/** Whose lessons the caller works on. */
public final class LessonOwners {
  private LessonOwners() {}

  public static Long ownerId(final RequestContext ctx) {
    return ActorIds.userIdOf(ctx.actor()).orElseThrow(VideoLessonErrors::ownerRequired);
  }
}
