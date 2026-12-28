package io.trellis.identity.application.view;

import java.time.Instant;

/** A verified external identity either opens a session or must first prove it owns an account. */
public sealed interface OAuthSignInOutcome {

  record SignedIn(IssuedSession session) implements OAuthSignInOutcome {}

  record LinkRequired(String linkToken, String email, Instant expiresAt)
      implements OAuthSignInOutcome {
    /** Leaves the raw token out of any log line. */
    @Override
    public String toString() {
      return "LinkRequired[expiresAt=" + expiresAt + "]";
    }
  }
}
