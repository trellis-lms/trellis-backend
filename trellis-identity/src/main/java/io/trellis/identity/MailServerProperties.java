package io.trellis.identity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.annotation.Value;

/**
 * What a deployment allows for the mail server an administrator sets. The defaults are
 * production's; only a development profile relaxes them, and production refuses to start relaxed.
 */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class MailServerProperties {

  /** Any port, a private address and no sign-in. */
  @Value("${trellis.identity.mail.allow-local-server:false}")
  private boolean allowLocalServer;

  /** A server that offers no TLS. */
  @Value("${trellis.identity.mail.allow-plaintext:false}")
  private boolean allowPlaintext;

  /** The catcher used while no setting is stored; blank means none. */
  @Value("${trellis.identity.mail.development-host:}")
  private String developmentHost;

  @Value("${trellis.identity.mail.development-port:1025}")
  private int developmentPort;

  @Value("${trellis.identity.mail.development-from:no-reply@example.test}")
  private String developmentFrom;
}
