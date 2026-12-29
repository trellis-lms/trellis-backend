package io.trellis.identity.infrastructure.client;

import io.trellis.identity.IdentityProperties;
import io.trellis.identity.MailServerProperties;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import java.net.URI;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start production with links nobody outside the server can open, or with the mail
 * server rules relaxed. The mail server itself is set by an administrator and needs nothing at
 * start.
 */
@Component
@ConditionalOnServingApp
@RequiredArgsConstructor
public class ProductionMailGuard implements InitializingBean {
  private static final String PRODUCTION_PROFILE = "prod";
  private static final String SECURE_SCHEME = "https";
  private final Environment environment;
  private final IdentityProperties properties;
  private final MailServerProperties mailServer;

  @Override
  public void afterPropertiesSet() {
    if (!environment.matchesProfiles(PRODUCTION_PROFILE)) {
      return;
    }
    if (mailServer.allowLocalServer() || mailServer.allowPlaintext()) {
      throw new IllegalStateException(IdentityMessages.MAIL_ALLOWANCE_IN_PRODUCTION);
    }
    requirePublic(properties.verifyEmailUri(), "TRELLIS_IDENTITY_VERIFY_EMAIL_URI");
    requirePublic(properties.webUri(), "TRELLIS_IDENTITY_WEB_URI");
  }

  private static void requirePublic(final URI link, final String variable) {
    if (!SECURE_SCHEME.equalsIgnoreCase(link.getScheme()) || isLocal(link.getHost())) {
      throw new IllegalStateException(IdentityMessages.MAIL_LINK_NOT_PUBLIC.formatted(variable));
    }
  }

  private static boolean isLocal(final String host) {
    if (host == null) {
      return true;
    }
    final String name = host.toLowerCase(Locale.ROOT);
    return name.equals("localhost")
        || name.endsWith(".localhost")
        || name.startsWith("127.")
        || name.equals("0.0.0.0")
        || name.equals("[::1]");
  }
}
