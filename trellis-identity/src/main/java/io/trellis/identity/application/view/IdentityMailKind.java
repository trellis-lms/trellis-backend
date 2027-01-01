package io.trellis.identity.application.view;

/** Which account mail is queued. The names are stored in the sealed payload; never rename one. */
public enum IdentityMailKind {
  VERIFY_EMAIL,
  RESET_PASSWORD,
  /** A reset code sent because an address still waiting for confirmation was registered again. */
  FINISH_SIGN_UP,
  ACCOUNT_EXISTS,
  ACCOUNT_EXISTS_GOOGLE,
  PASSWORD_SET,
  /** A verification link for the address an account is to move to. */
  VERIFY_NEW_EMAIL
}
