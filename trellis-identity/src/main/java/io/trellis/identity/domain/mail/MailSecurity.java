package io.trellis.identity.domain.mail;

/** How the connection to the mail server is encrypted. */
public enum MailSecurity {
  /** A plain connection upgraded with the STARTTLS command. */
  STARTTLS,
  /** TLS from the first byte. */
  TLS
}
