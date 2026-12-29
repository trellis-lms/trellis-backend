package io.trellis.identity.domain.user;

/** What an administrator did to an account; each value is one row kind of the permanent history. */
public enum UserAdminActionType {
  SUSPENDED,
  RESTORED,
  SESSION_REVOKED,
  SESSIONS_REVOKED,
  PASSWORD_SET
}
