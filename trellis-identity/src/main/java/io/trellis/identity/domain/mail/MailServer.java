package io.trellis.identity.domain.mail;

/**
 * A mail server ready to be used, password in clear. {@code username} is null for a server that
 * takes no sign-in, which only a development profile allows.
 */
public record MailServer(
    String host,
    int port,
    MailSecurity security,
    String username,
    String password,
    String fromName,
    String fromAddress) {
  @Override
  public String toString() {
    return "MailServer[host=%s, port=%d, security=%s, password=***]"
        .formatted(host, port, security);
  }
}
