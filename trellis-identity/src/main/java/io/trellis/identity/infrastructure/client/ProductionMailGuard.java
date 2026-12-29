package io.trellis.identity.infrastructure.client;

import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.platform.persistence.ConditionalOnServingApp;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.net.URI;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Refuses to start production with mail settings that would start fine and then lose every account
 * mail, or send links nobody outside the server can open.
 */
@Component
@ConditionalOnServingApp
@RequiredArgsConstructor
public class ProductionMailGuard implements InitializingBean {
  private static final String PRODUCTION_PROFILE = "prod";
  private static final String SECURE_SCHEME = "https";
  private static final Map<String, String> REQUIRED =
      Map.of(
          "spring.mail.host", "TRELLIS_SMTP_HOST",
          "spring.mail.username", "TRELLIS_SMTP_USERNAME",
          "spring.mail.password", "TRELLIS_SMTP_PASSWORD");

  private final Environment environment;
  private final IdentityProperties properties;

  @Override
  public void afterPropertiesSet() {
    if (!environment.matchesProfiles(PRODUCTION_PROFILE)) {
      return;
    }
    // Spring Boot binds an unset ${VARIABLE} under spring.mail as that literal text.
    REQUIRED.forEach(this::require);
    requirePublic(properties.verifyEmailUri(), "TRELLIS_IDENTITY_VERIFY_EMAIL_URI");
    requirePublic(properties.webUri(), "TRELLIS_IDENTITY_WEB_URI");
    if (isLocal(senderDomain())) {
      throw new IllegalStateException(IdentityMessages.MAIL_SENDER_INVALID);
    }
  }

  private void require(final String key, final String variable) {
    final String value = environment.getProperty(key, "");
    if (value.isBlank() || value.startsWith("${")) {
      throw new IllegalStateException(IdentityMessages.MAIL_SETTING_MISSING.formatted(variable));
    }
  }

  private static void requirePublic(final URI link, final String variable) {
    if (!SECURE_SCHEME.equalsIgnoreCase(link.getScheme()) || isLocal(link.getHost())) {
      throw new IllegalStateException(IdentityMessages.MAIL_LINK_NOT_PUBLIC.formatted(variable));
    }
  }

  private String senderDomain() {
    try {
      final InternetAddress sender = new InternetAddress(properties.mailFrom(), true);
      final String address = sender.getAddress();
      return address.substring(address.lastIndexOf('@') + 1);
    } catch (AddressException invalid) {
      throw new IllegalStateException(IdentityMessages.MAIL_SENDER_INVALID, invalid);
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
