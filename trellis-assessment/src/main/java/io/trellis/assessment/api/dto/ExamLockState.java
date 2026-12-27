package io.trellis.assessment.api.dto;

/** Where the browser and login binding of a running timed paper stands. */
public enum ExamLockState {
  /** Only the bound login and browser can write the paper. */
  LOCKED,
  /** A recovery was allowed and not yet used. */
  RECOVERY_PENDING
}
