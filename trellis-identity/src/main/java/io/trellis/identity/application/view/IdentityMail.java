package io.trellis.identity.application.view;

import io.trellis.identity.domain.action.UserActionType;

/** {@code language} is a BCP 47 tag; mail queued before it existed has none. */
public record IdentityMail(
    UserActionType type, String email, String displayName, String secret, String language) {
  @Override
  public String toString() {
    return "IdentityMail[redacted]";
  }
}
