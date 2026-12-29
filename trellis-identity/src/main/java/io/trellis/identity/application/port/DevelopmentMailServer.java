package io.trellis.identity.application.port;

import io.trellis.identity.domain.mail.MailServer;
import java.util.Optional;

/** The mail catcher a development profile uses while no setting is stored; empty elsewhere. */
public interface DevelopmentMailServer {
  Optional<MailServer> server();
}
