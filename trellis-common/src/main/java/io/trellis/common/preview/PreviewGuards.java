package io.trellis.common.preview;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.CommonMessages;
import io.trellis.common.error.PlatformErrorCode;
import io.trellis.common.error.TrellisException;

/** Failures raised when a request under an audience preview tries to change the world. */
public final class PreviewGuards {
  private PreviewGuards() {}

  /** What a client sees when it sends a write under a lens. */
  public static TrellisException readOnly() {
    return new TrellisException(
        PlatformErrorCode.PREVIEW_READ_ONLY, CommonMessages.PREVIEW_READ_ONLY);
  }

  /**
   * Last line of defence for code that persists a side effect (outbox, audit): the HTTP edge
   * already refuses writes under a lens, so reaching this is a bug, not a client error.
   *
   * @throws TrellisException {@code PREVIEW_SIDE_EFFECT_FORBIDDEN} when {@code ctx} carries a lens
   */
  public static void forbidSideEffects(final RequestContext ctx) {
    if (ctx.preview().isPresent()) {
      throw new TrellisException(
          PlatformErrorCode.PREVIEW_SIDE_EFFECT_FORBIDDEN,
          CommonMessages.PREVIEW_SIDE_EFFECT_FORBIDDEN);
    }
  }
}
