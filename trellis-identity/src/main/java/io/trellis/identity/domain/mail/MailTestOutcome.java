package io.trellis.identity.domain.mail;

/** What a test mail ran into. It names a cause and never carries the server's own words. */
public enum MailTestOutcome {
  SENT,
  CANNOT_CONNECT,
  CERTIFICATE,
  SIGN_IN_REFUSED,
  SENDER_REFUSED,
  FAILED
}
