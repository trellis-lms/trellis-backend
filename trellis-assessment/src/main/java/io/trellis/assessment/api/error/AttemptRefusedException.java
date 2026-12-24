package io.trellis.assessment.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.ErrorCode;

/**
 * A refusal that may follow a paper being handed in by the clock in the same request, so the
 * transaction commits: the hand-in stands although the request is refused.
 */
public class AttemptRefusedException extends ConflictException {
  public AttemptRefusedException(final ErrorCode errorCode, final String message) {
    super(errorCode, message);
  }
}
