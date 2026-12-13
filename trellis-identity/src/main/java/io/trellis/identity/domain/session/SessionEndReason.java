package io.trellis.identity.domain.session;

/** Reason a login session ended, recorded for error mapping and permanent session history. */
public enum SessionEndReason {
  LOGOUT,
  REPLACED,
  PASSWORD_RESET,
  REPLAY,
  /** Both tokens lapsed; written to the history when the live row is purged. */
  EXPIRED
}
