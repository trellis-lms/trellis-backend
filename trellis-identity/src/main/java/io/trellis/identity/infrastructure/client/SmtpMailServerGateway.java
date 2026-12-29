package io.trellis.identity.infrastructure.client;

import io.trellis.identity.application.port.MailServerGateway;
import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailTestOutcome;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.security.cert.CertificateException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.eclipse.angus.mail.smtp.SMTPSenderFailedException;
import org.eclipse.angus.mail.util.MailConnectException;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SmtpMailServerGateway implements MailServerGateway {
  private static final int MAX_CAUSES = 30;
  private static final String SENDER_COMMAND = "MAIL";

  private final MailSenderFactory factory;

  @Override
  public MailTestOutcome sendTest(
      final MailServer server, final String recipient, final Locale locale) {
    try {
      final JavaMailSender sender = factory.sender(server);
      sender.send(
          MailMessages.message(
              sender,
              server.fromName(),
              server.fromAddress(),
              recipient,
              IdentityMailContent.test(locale)));
      return MailTestOutcome.SENT;
    } catch (MailException failure) {
      final MailTestOutcome outcome = classify(failure);
      // The server's words may repeat an address or a secret; the outcome and class are enough.
      log.warn("Test mail failed: outcome={} cause={}", outcome, failure.getClass().getName());
      return outcome;
    }
  }

  static MailTestOutcome classify(final MailException failure) {
    final List<Throwable> causes = causes(failure);
    if (failure instanceof MailAuthenticationException
        || causes.stream().anyMatch(AuthenticationFailedException.class::isInstance)) {
      return MailTestOutcome.SIGN_IN_REFUSED;
    }
    if (causes.stream()
        .anyMatch(
            cause ->
                cause instanceof CertificateException
                    || cause instanceof SSLHandshakeException
                    || cause instanceof SSLPeerUnverifiedException)) {
      return MailTestOutcome.CERTIFICATE;
    }
    if (causes.stream().anyMatch(SmtpMailServerGateway::refusesSender)) {
      return MailTestOutcome.SENDER_REFUSED;
    }
    if (causes.stream()
        .anyMatch(
            cause ->
                cause instanceof MailConnectException
                    || cause instanceof ConnectException
                    || cause instanceof SocketTimeoutException
                    || cause instanceof UnknownHostException
                    || cause instanceof IOException)) {
      return MailTestOutcome.CANNOT_CONNECT;
    }
    return MailTestOutcome.FAILED;
  }

  private static boolean refusesSender(final Throwable cause) {
    if (cause instanceof SMTPSenderFailedException) {
      return true;
    }
    return cause instanceof SMTPSendFailedException refused
        && refused.getCommand() != null
        && refused.getCommand().startsWith(SENDER_COMMAND);
  }

  /** Every exception behind a failure: causes, chained messaging errors and per-message ones. */
  private static List<Throwable> causes(final Throwable failure) {
    final List<Throwable> found = new ArrayList<>();
    final Deque<Throwable> pending = new ArrayDeque<>();
    pending.add(failure);
    while (!pending.isEmpty() && found.size() < MAX_CAUSES) {
      final Throwable next = pending.remove();
      if (found.contains(next)) {
        continue;
      }
      found.add(next);
      if (next.getCause() != null) {
        pending.add(next.getCause());
      }
      if (next instanceof MessagingException messaging && messaging.getNextException() != null) {
        pending.add(messaging.getNextException());
      }
      if (next instanceof MailSendException sending) {
        pending.addAll(List.of(sending.getMessageExceptions()));
      }
    }
    return found;
  }
}
