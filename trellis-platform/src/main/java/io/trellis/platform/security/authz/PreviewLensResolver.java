package io.trellis.platform.security.authz;

import io.trellis.common.context.RequestContext;
import io.trellis.common.error.TrellisException;
import io.trellis.common.preview.PreviewLens;

/**
 * Turns the preview id a request names into the lens it runs under. The web edge calls it only when
 * the request carries the preview header, so an ordinary request never reaches it.
 *
 * <p>It fails closed: any preview that is not usable right now by this caller is an error, never an
 * empty answer that would let the request through unlensed.
 */
@FunctionalInterface
public interface PreviewLensResolver {

  /**
   * @param ctx the request as authenticated, without a lens
   * @param previewId the header value exactly as the client sent it, not yet validated
   * @throws TrellisException when the value is not a preview id, or the preview is unknown, ended,
   *     expired, not the caller's, bound to another login, owned by an account that is no longer
   *     active, or no longer permitted
   */
  PreviewLens resolve(RequestContext ctx, String previewId);
}
