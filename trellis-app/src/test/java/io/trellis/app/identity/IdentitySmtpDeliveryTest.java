package io.trellis.app.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.trellis.app.support.IdentityRegistrationFixtures;
import io.trellis.app.support.MailWorkerFixture;
import io.trellis.app.support.SecurityTestContext;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.MailServerProperties;
import io.trellis.identity.domain.mail.MailSecurity;
import io.trellis.identity.domain.mail.MailServer;
import io.trellis.identity.domain.mail.MailTestOutcome;
import io.trellis.identity.infrastructure.client.GuardedMailServerPolicy;
import io.trellis.identity.infrastructure.client.MailSenderFactory;
import io.trellis.identity.infrastructure.client.OutgoingMail;
import io.trellis.identity.infrastructure.client.SmtpMailServerGateway;
import io.trellis.identity.infrastructure.client.SmtpUserMailSender;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobRepository;
import io.trellis.identity.infrastructure.persistence.mail.IdentityMailJobStatus;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mail.MailException;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The real sender with the production SMTP rules, against a mail catcher that demands STARTTLS and
 * a password, and against servers that misbehave.
 */
@SecurityTestContext
@RequiredArgsConstructor
class IdentitySmtpDeliveryTest {
  private static final String IMAGE =
      "ghcr.io/axllent/mailpit@sha256:23a2ef85bc50853ab3093645d1d64679afd8887e89da5e48a88940c172591a4e";
  private static final int SMTP_PORT = 1025;
  private static final int API_PORT = 8025;
  private static final String USER = "mailer";
  private static final String PASSWORD = "fixture-only";
  private static final String STORE_PASSWORD = "changeit";
  private static final String LINK = "https://example.test/verify-email?token=raw-token";

  @SuppressWarnings("resource")
  private static final GenericContainer<?> MAILPIT =
      new GenericContainer<>(IMAGE)
          .withExposedPorts(SMTP_PORT, API_PORT)
          .withEnv("MP_SMTP_TLS_CERT", "/tmp/cert.pem")
          .withEnv("MP_SMTP_TLS_KEY", "/tmp/key.pem")
          .withEnv("MP_SMTP_REQUIRE_STARTTLS", "true")
          .withEnv("MP_SMTP_AUTH", USER + ":" + PASSWORD)
          .waitingFor(Wait.forHttp("/readyz").forPort(API_PORT));

  private static SSLContext trustingTheTestCertificate;

  private final IdentityProperties identity;
  private final IdentityRegistrationFixtures fixtures;
  private final IdentityMailJobRepository mailJobs;
  private final MailWorkerFixture workers;
  private final JsonMapper json;

  @BeforeAll
  static void startCatcherWithItsOwnCertificate(@TempDir final Path directory) throws Exception {
    val store = directory.resolve("smtp.p12");
    val keytool =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
                "-genkeypair",
                "-alias",
                "smtp",
                "-keyalg",
                "RSA",
                "-dname",
                "CN=localhost",
                "-ext",
                "SAN=dns:localhost,ip:127.0.0.1",
                "-validity",
                "2",
                "-storetype",
                "PKCS12",
                "-keystore",
                store.toString(),
                "-storepass",
                STORE_PASSWORD)
            .inheritIO()
            .start();
    assertEquals(0, keytool.waitFor());

    val keys = KeyStore.getInstance("PKCS12");
    try (val input = Files.newInputStream(store)) {
      keys.load(input, STORE_PASSWORD.toCharArray());
    }
    val certificate = keys.getCertificate("smtp");
    val trusted = KeyStore.getInstance("PKCS12");
    trusted.load(null, null);
    trusted.setCertificateEntry("smtp", certificate);
    val managers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
    managers.init(trusted);
    trustingTheTestCertificate = SSLContext.getInstance("TLS");
    trustingTheTestCertificate.init(null, managers.getTrustManagers(), null);

    MAILPIT
        .withCopyToContainer(pem("CERTIFICATE", certificate.getEncoded()), "/tmp/cert.pem")
        .withCopyToContainer(
            pem("PRIVATE KEY", keys.getKey("smtp", STORE_PASSWORD.toCharArray()).getEncoded()),
            "/tmp/key.pem")
        .start();
  }

  @ParameterizedTest
  @CsvSource({
    "vi,Xác minh email Trellis của bạn,Chào bạn",
    "zh-CN,验证您的 Trellis 邮箱,您好",
    "en,Verify your Trellis email,Hello"
  })
  void eachLanguageArrivesReadableInBothParts(
      final String language, final String subject, final String greeting) throws Exception {
    // Given
    val recipient = fixtures.registration().email();

    // When
    catcher().sendEmailVerification(recipient, "raw-token", Locale.forLanguageTag(language));

    // Then
    val id = received(recipient);
    val message = api("/api/v1/message/" + id);
    assertEquals(subject, message.get("Subject").asString());
    assertTrue(message.get("Text").asString().contains(greeting));
    assertTrue(message.get("Text").asString().contains(LINK));
    assertTrue(message.get("HTML").asString().contains(greeting));
    assertTrue(message.get("HTML").asString().contains("href=\"" + LINK + "\""));
    // A header may only carry ASCII, so anything else has to arrive encoded.
    val raw = get("/api/v1/message/" + id + "/raw");
    assertEquals(
        !"en".equals(language), raw.lines().anyMatch(line -> line.startsWith("Subject: =?UTF-8?")));
  }

  @Test
  void serverWithoutStartTlsNeverSeesThePassword() throws Exception {
    // Given
    val heard = new CopyOnWriteArrayList<String>();
    try (val server = new ServerSocket(0)) {
      Thread.ofVirtual().start(() -> answerWithoutStartTls(server, heard));
      val sender = sender(server.getLocalPort());

      // When & Then
      assertThrows(
          MailException.class,
          () -> sender.sendPasswordResetCode("a@example.test", "Lan", "PW-code", Locale.ENGLISH));
    }
    assertTrue(heard.stream().anyMatch(line -> line.startsWith("EHLO")));
    assertFalse(heard.stream().anyMatch(line -> line.startsWith("AUTH")));
    assertFalse(heard.stream().anyMatch(line -> line.startsWith("MAIL")));
  }

  @Test
  void closedPortFailsAtOnce() throws Exception {
    // Given
    final int port;
    try (val server = new ServerSocket(0)) {
      port = server.getLocalPort();
    }

    // When & Then
    assertThrows(
        MailException.class,
        () -> sender(port).sendEmailVerification("a@example.test", "raw-token", Locale.ENGLISH));
  }

  @Test
  void workerGivesUpOnASilentServerAndDeliversOnceItIsBack() throws Exception {
    // Given
    val account = fixtures.pendingAccount();
    try (val silent = new ServerSocket(0)) {
      val started = Instant.now();

      // When: the connection is accepted by the system and never answered.
      workers.at(started, sender(silent.getLocalPort())).tick();

      // Then
      assertTrue(Duration.between(started, Instant.now()).toSeconds() < 30);
      val waiting = mailJobs.findById(account.mailJobId()).orElseThrow();
      assertEquals(IdentityMailJobStatus.PENDING, waiting.getStatus());
      assertEquals(1, waiting.getAttempts());

      // When
      workers.at(waiting.getNextAttemptAt(), catcher()).tick();

      // Then
      assertEquals(
          IdentityMailJobStatus.SENT,
          mailJobs.findById(account.mailJobId()).orElseThrow().getStatus());
      assertNotNull(received(account.registration().email()));
    } finally {
      mailJobs.deleteById(account.mailJobId());
    }
  }

  private SmtpUserMailSender catcher() {
    return senderFor(MAILPIT.getHost(), MAILPIT.getMappedPort(SMTP_PORT), PASSWORD);
  }

  private SmtpUserMailSender sender(final int port) {
    return senderFor("localhost", port, PASSWORD);
  }

  private SmtpUserMailSender senderFor(final String host, final int port, final String password) {
    val mail =
        factory(trustingTheTestCertificate.getSocketFactory()).sender(server(host, port, password));
    return new SmtpUserMailSender(
        () -> new OutgoingMail.Current(mail, "Trellis", "no-reply@example.test"), identity);
  }

  /** The production rules but for the address and port, which are the catcher's. */
  private static MailSenderFactory factory(final SSLSocketFactory trust) {
    val rules = new MailServerProperties(true, false, "", 1025, "no-reply@example.test");
    return new MailSenderFactory(rules, new GuardedMailServerPolicy(rules), trust);
  }

  private static MailServer server(final String host, final int port, final String password) {
    return new MailServer(
        host, port, MailSecurity.STARTTLS, USER, password, "Trellis", "no-reply@example.test");
  }

  @ParameterizedTest
  @CsvSource({
    "true,fixture-only,SENT",
    "true,wrong,SIGN_IN_REFUSED",
    "false,fixture-only,CERTIFICATE"
  })
  void aTestMailSaysWhatWentWrong(
      final boolean trusted, final String password, final MailTestOutcome expected) {
    // Given
    val gateway =
        new SmtpMailServerGateway(
            factory(trusted ? trustingTheTestCertificate.getSocketFactory() : null));

    // When
    val outcome =
        gateway.sendTest(
            server("localhost", MAILPIT.getMappedPort(SMTP_PORT), password),
            "admin@example.test",
            Locale.ENGLISH);

    // Then
    assertEquals(expected, outcome);
  }

  private static void answerWithoutStartTls(final ServerSocket server, final List<String> heard) {
    try (Socket socket = server.accept();
        val input =
            new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
        val output = socket.getOutputStream()) {
      output.write("220 fake\r\n".getBytes(StandardCharsets.US_ASCII));
      for (String line = input.readLine(); line != null; line = input.readLine()) {
        heard.add(line);
        val reply = line.startsWith("EHLO") ? "250-fake\r\n250 AUTH PLAIN LOGIN\r\n" : "250 ok\r\n";
        output.write(reply.getBytes(StandardCharsets.US_ASCII));
      }
    } catch (IOException closed) {
      // The client hanging up is the expected end.
    }
  }

  private String received(final String recipient) throws Exception {
    for (val message : api("/api/v1/messages?limit=100").get("messages")) {
      if (recipient.equalsIgnoreCase(message.get("To").get(0).get("Address").asString())) {
        return message.get("ID").asString();
      }
    }
    return null;
  }

  private JsonNode api(final String path) throws Exception {
    return json.readTree(get(path));
  }

  private String get(final String path) throws Exception {
    val address = "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(API_PORT) + path;
    try (val client = HttpClient.newHttpClient()) {
      return client
          .send(
              HttpRequest.newBuilder(URI.create(address)).build(),
              HttpResponse.BodyHandlers.ofString())
          .body();
    }
  }

  private static Transferable pem(final String type, final byte[] bytes) {
    val body = Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(bytes);
    return Transferable.of(
        "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n");
  }
}
