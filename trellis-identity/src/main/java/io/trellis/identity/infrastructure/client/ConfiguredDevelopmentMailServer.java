package io.trellis.identity.infrastructure.client;

import io.trellis.identity.MailServerProperties;
import io.trellis.identity.application.port.DevelopmentMailServer;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailServer;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ConfiguredDevelopmentMailServer implements DevelopmentMailServer {
  private static final String SENDER_NAME = "Trellis";

  private final MailServerProperties properties;

  @Override
  public Optional<MailServer> server() {
    if (!properties.allowLocalServer() || properties.developmentHost().isBlank()) {
      return Optional.empty();
    }
    return Optional.of(
        new MailServer(
            properties.developmentHost(),
            properties.developmentPort(),
            MailSecurity.STARTTLS,
            null,
            null,
            SENDER_NAME,
            properties.developmentFrom()));
  }
}
