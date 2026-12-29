package io.trellis.identity.infrastructure.client;

import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.application.support.MailServers;
import io.trellis.identity.domain.mail.MailServer;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailPreparationException;
import org.springframework.stereotype.Component;

/**
 * Reads the setting for every mail, so a change works at once in every instance; the sender itself
 * is rebuilt only when the setting differs.
 */
@Component
@RequiredArgsConstructor
class ConfiguredOutgoingMail implements OutgoingMail {
  private record Built(MailServer server, Current current) {}

  private final MailServers servers;
  private final MailSenderFactory factory;
  private final AtomicReference<Built> cache = new AtomicReference<>();

  @Override
  public Current current() {
    final MailServer server =
        servers
            .current()
            .orElseThrow(() -> new MailPreparationException(IdentityMessages.MAIL_NOT_SET_UP));
    final Built cached = cache.get();
    if (cached != null && cached.server().equals(server)) {
      return cached.current();
    }
    final Current built =
        new Current(factory.sender(server), server.fromName(), server.fromAddress());
    cache.set(new Built(server, built));
    return built;
  }
}
