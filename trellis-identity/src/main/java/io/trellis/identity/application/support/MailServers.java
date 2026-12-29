package io.trellis.identity.application.support;

import io.trellis.identity.api.MailAvailability;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.DevelopmentMailServer;
import io.trellis.identity.application.port.MailSettingCipher;
import io.trellis.identity.application.port.MailSettingsRepository;
import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailSettings;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The mail server in force now: the stored setting, read on every call. */
@Component
@RequiredArgsConstructor
public class MailServers implements MailAvailability {
  private final MailSettingsRepository settings;
  private final MailSettingCipher cipher;
  private final DevelopmentMailServer developmentServer;

  public Optional<MailServer> current() {
    return settings.find().map(this::opened).or(developmentServer::server);
  }

  @Override
  public boolean isMailAvailable() {
    return settings.find().isPresent() || developmentServer.server().isPresent();
  }

  /** For a flow that ends in a mail; the answer is the same for every address. */
  public void requireAvailable() {
    if (!isMailAvailable()) {
      throw IdentityErrors.mailNotAvailable();
    }
  }

  /** The stored password in clear, or null for a server without one. */
  public String passwordOf(final MailSettings stored) {
    return stored.password() == null
        ? null
        : cipher.open(
            stored.host(), stored.port(), stored.security(), stored.username(), stored.password());
  }

  private MailServer opened(final MailSettings stored) {
    return new MailServer(
        stored.host(),
        stored.port(),
        stored.security(),
        stored.username(),
        passwordOf(stored),
        stored.fromName(),
        stored.fromAddress());
  }
}
