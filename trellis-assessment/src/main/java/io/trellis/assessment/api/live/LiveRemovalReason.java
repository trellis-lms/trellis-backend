package io.trellis.assessment.api.live;

/** Why a connection was told to leave. */
public enum LiveRemovalReason {
  BY_TEACHER,
  LEFT_CLASS,
  /** No seat was left; the code of the readable error is {@code LIVE_CHALLENGE_FULL}. */
  ROOM_FULL
}
