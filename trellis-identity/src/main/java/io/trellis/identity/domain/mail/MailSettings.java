package io.trellis.identity.domain.mail;

import java.time.Instant;
import java.util.Objects;

/** The one stored mail server setting. */
public record MailSettings(
    String host,
    int port,
    MailSecurity security,
    String username,
    SealedPassword password,
    Instant passwordChangedAt,
    String fromName,
    String fromAddress,
    long version,
    Instant updatedAt,
    Long updatedBy,
    Instant lastTestAt,
    MailTestOutcome lastTestOutcome) {

  /** Whether a password sealed for this setting may be used for that server. */
  public boolean sameConnection(
      final String otherHost,
      final int otherPort,
      final MailSecurity otherSecurity,
      final String otherUsername) {
    return host.equals(otherHost)
        && port == otherPort
        && security == otherSecurity
        && Objects.equals(username, otherUsername);
  }
}
