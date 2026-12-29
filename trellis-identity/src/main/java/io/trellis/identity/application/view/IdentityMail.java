package io.trellis.identity.application.view;

/** {@code language} is a BCP 47 tag; mail queued before it existed has none. */
public record IdentityMail(
    IdentityMailKind type, String email, String displayName, String secret, String language) {
  @Override
  public String toString() {
    return "IdentityMail[redacted]";
  }
}
