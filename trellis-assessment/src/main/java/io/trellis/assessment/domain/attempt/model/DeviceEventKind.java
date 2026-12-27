package io.trellis.assessment.domain.attempt.model;

public enum DeviceEventKind {
  /** A second person tried to take an exam on a device that already runs one. */
  DEVICE_IN_USE,
  /** Another browser or login session tried to reach a bound paper. */
  MISMATCH,
  /** The same browser came back with a new login session. */
  SESSION_REBOUND,
  RECOVERY_GRANTED,
  /** A granted recovery was used by another session or browser. */
  RECOVERED
}
