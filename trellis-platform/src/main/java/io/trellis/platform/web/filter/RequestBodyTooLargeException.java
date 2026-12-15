package io.trellis.platform.web.filter;

import io.trellis.common.error.CommonMessages;
import java.io.IOException;

/**
 * Thrown from a body read that passed the cap. An IOException so message converters treat it as a
 * failed read; the framework problem mapper finds it in the cause chain and answers 413.
 */
public final class RequestBodyTooLargeException extends IOException {
  public RequestBodyTooLargeException(final long limit) {
    super(CommonMessages.REQUEST_BODY_TOO_LARGE.formatted(limit));
  }
}
