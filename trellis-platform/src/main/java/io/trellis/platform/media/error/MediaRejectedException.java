package io.trellis.platform.media.error;

import io.trellis.common.error.TrellisException;

/**
 * An uploaded file that failed its check. The confirming transaction commits anyway, because the
 * row and the object are removed before this is thrown.
 */
public class MediaRejectedException extends TrellisException {
  public MediaRejectedException(final MediaErrorCode code, final String message) {
    super(code, message);
  }
}
