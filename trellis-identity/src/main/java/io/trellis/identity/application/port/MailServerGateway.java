package io.trellis.identity.application.port;

import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailTestOutcome;
import java.util.Locale;

public interface MailServerGateway {
  /** Sends one test mail through {@code server} now and says how it went. */
  MailTestOutcome sendTest(MailServer server, String recipient, Locale locale);
}
