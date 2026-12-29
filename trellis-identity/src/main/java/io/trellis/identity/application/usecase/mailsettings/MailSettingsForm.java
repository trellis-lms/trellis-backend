package io.trellis.identity.application.usecase.mailsettings;

import io.trellis.identity.domain.mail.MailSecurity;
import java.util.Locale;

/**
 * What an administrator typed. A blank password means "the stored one", which is only accepted
 * while host, port, security and user name stay what they were.
 */
public record MailSettingsForm(
    String host,
    int port,
    MailSecurity security,
    String username,
    String password,
    String fromName,
    String fromAddress) {
  public MailSettingsForm {
    host = host.strip().toLowerCase(Locale.ROOT);
    username = username == null || username.isBlank() ? null : username.strip();
    password = password == null || password.isEmpty() ? null : password;
    fromName = fromName.strip();
    fromAddress = fromAddress.strip();
  }

  @Override
  public String toString() {
    return "MailSettingsForm[host=%s, port=%d, security=%s, password=***]"
        .formatted(host, port, security);
  }
}
