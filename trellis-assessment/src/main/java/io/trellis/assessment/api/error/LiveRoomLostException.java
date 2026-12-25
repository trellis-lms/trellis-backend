package io.trellis.assessment.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.ErrorCode;

/** A write of a room found its epoch gone: this process no longer owns the room. */
public class LiveRoomLostException extends ConflictException {
  public LiveRoomLostException(final ErrorCode errorCode, final String message) {
    super(errorCode, message);
  }
}
