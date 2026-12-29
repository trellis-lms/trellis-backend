package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.trellis.identity.MailServerProperties;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailTestOutcome;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SmtpMailServerGatewayTest {
  private final MailServerProperties local =
      new MailServerProperties(true, true, "", 1025, "no-reply@example.test");
  private final SmtpMailServerGateway gateway =
      new SmtpMailServerGateway(new MailSenderFactory(local, new GuardedMailServerPolicy(local)));

  @Test
  void aRefusedSenderIsNamedAsSuch() throws Exception {
    try (ServerSocket server = new ServerSocket(0)) {
      Thread.ofVirtual().start(() -> answer(server, "550 sender not allowed"));

      // When
      final MailTestOutcome outcome = send(server.getLocalPort(), MailSecurity.STARTTLS);

      // Then
      assertEquals(MailTestOutcome.SENDER_REFUSED, outcome);
    }
  }

  @Test
  void anAcceptedMailIsSent() throws Exception {
    try (ServerSocket server = new ServerSocket(0)) {
      Thread.ofVirtual().start(() -> answer(server, "250 ok"));

      // When & Then
      assertEquals(MailTestOutcome.SENT, send(server.getLocalPort(), MailSecurity.STARTTLS));
    }
  }

  @ParameterizedTest
  @EnumSource(MailSecurity.class)
  void aClosedPortCannotBeConnected(final MailSecurity security) throws Exception {
    // Given
    final int port;
    try (ServerSocket server = new ServerSocket(0)) {
      port = server.getLocalPort();
    }

    // When & Then
    assertEquals(MailTestOutcome.CANNOT_CONNECT, send(port, security));
  }

  private MailTestOutcome send(final int port, final MailSecurity security) {
    return gateway.sendTest(
        new MailServer("localhost", port, security, null, null, "Trellis", "no-reply@example.test"),
        "admin@example.test",
        Locale.ENGLISH);
  }

  private static void answer(final ServerSocket server, final String toSender) {
    try (Socket socket = server.accept();
        BufferedReader input =
            new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
        OutputStream output = socket.getOutputStream()) {
      reply(output, "220 fake");
      boolean body = false;
      for (String line = input.readLine(); line != null; line = input.readLine()) {
        if (body) {
          if (".".equals(line)) {
            body = false;
            reply(output, "250 ok");
          }
        } else if (line.startsWith("MAIL")) {
          reply(output, toSender);
        } else if ("DATA".equals(line)) {
          body = true;
          reply(output, "354 go on");
        } else {
          reply(output, "250 ok");
        }
      }
    } catch (IOException closed) {
      // The client hanging up is the expected end.
    }
  }

  private static void reply(final OutputStream output, final String text) throws IOException {
    output.write((text + "\r\n").getBytes(StandardCharsets.US_ASCII));
    output.flush();
  }
}
