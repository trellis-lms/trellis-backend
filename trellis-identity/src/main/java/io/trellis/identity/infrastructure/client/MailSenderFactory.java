package io.trellis.identity.infrastructure.client;

import io.trellis.identity.MailServerProperties;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailServer;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import javax.net.ssl.SSLSocketFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

/** A sender for one server: always TLS with certificate and name checks, and timeouts. */
@Component
public class MailSenderFactory {
  private static final String CONNECT_TIMEOUT_MILLIS = "5000";
  private static final String READ_TIMEOUT_MILLIS = "10000";
  private static final String WRITE_TIMEOUT_MILLIS = "10000";

  private final MailServerProperties properties;
  private final GuardedMailServerPolicy policy;
  private final SSLSocketFactory startTlsTrust;

  @Autowired
  public MailSenderFactory(
      final MailServerProperties properties, final GuardedMailServerPolicy policy) {
    this(properties, policy, null);
  }

  /** {@code startTlsTrust} replaces the system's trusted certificates after STARTTLS, in tests. */
  public MailSenderFactory(
      final MailServerProperties properties,
      final GuardedMailServerPolicy policy,
      final SSLSocketFactory startTlsTrust) {
    this.properties = properties;
    this.policy = policy;
    this.startTlsTrust = startTlsTrust;
  }

  public JavaMailSenderImpl sender(final MailServer server) {
    final boolean implicit = server.security() == MailSecurity.TLS;
    final String protocol = implicit ? "smtps" : "smtp";
    final String prefix = "mail." + protocol + ".";
    final Properties settings = new Properties();
    settings.put(prefix + "auth", Boolean.toString(server.username() != null));
    settings.put(prefix + "connectiontimeout", CONNECT_TIMEOUT_MILLIS);
    settings.put(prefix + "timeout", READ_TIMEOUT_MILLIS);
    settings.put(prefix + "writetimeout", WRITE_TIMEOUT_MILLIS);
    settings.put(prefix + "ssl.checkserveridentity", "true");
    settings.put(prefix + "socketFactory", new CheckedSocketFactory(policy));
    // Falling back would connect by name, past the address check.
    settings.put(prefix + "socketFactory.fallback", "false");
    if (!implicit) {
      settings.put(prefix + "starttls.enable", "true");
      settings.put(prefix + "starttls.required", Boolean.toString(!properties.allowPlaintext()));
      if (startTlsTrust != null) {
        settings.put(prefix + "ssl.socketFactory", startTlsTrust);
      }
    }

    final JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setProtocol(protocol);
    sender.setHost(server.host());
    sender.setPort(server.port());
    sender.setUsername(server.username());
    sender.setPassword(server.password());
    sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
    sender.setJavaMailProperties(settings);
    return sender;
  }
}
