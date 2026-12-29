package io.trellis.identity.domain.action;

/** One-time user action represented by a random emailed token. */
public enum UserActionType {
  VERIFY_EMAIL,
  RESET_PASSWORD,
  /**
   * The mail telling an account's owner that someone tried to register its address. Its token opens
   * nothing: a queued mail lives exactly as long as its row, and a newer notice replaces it.
   */
  ACCOUNT_EXISTS_NOTICE,
  PASSWORD_SET_NOTICE
}
