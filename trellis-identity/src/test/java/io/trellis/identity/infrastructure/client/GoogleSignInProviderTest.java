package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sun.net.httpserver.HttpServer;
import io.trellis.common.error.TrellisException;
import io.trellis.identity.GoogleSignInProperties;
import io.trellis.identity.api.error.IdentityErrorCode;
import io.trellis.identity.application.port.SignInProvider.CodeExchange;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;
import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;

/** An unreachable provider must answer "unavailable", never "rejected". */
class GoogleSignInProviderTest {
  private static final CodeExchange EXCHANGE =
      new CodeExchange("code", "verifier", "nonce", "http://localhost/callback");

  @Test
  void unreachableTokenEndpointIsUnavailable() throws IOException {
    // Given
    val provider = provider(closedAddress(), closedAddress());

    // When
    val failure = assertThrows(TrellisException.class, () -> provider.exchange(EXCHANGE));

    // Then
    assertEquals(IdentityErrorCode.OAUTH_PROVIDER_UNAVAILABLE, failure.errorCode());
  }

  @Test
  void unreachableKeySetIsUnavailable() throws IOException {
    // Given a well-formed RS256 token whose keys cannot be read
    val idToken = encode("{\"alg\":\"RS256\",\"kid\":\"k\"}") + "." + encode("{}") + ".c2ln";
    val body =
        ("{\"access_token\":\"a\",\"token_type\":\"Bearer\",\"id_token\":\"" + idToken + "\"}")
            .getBytes(StandardCharsets.UTF_8);
    val server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/token",
        exchange -> {
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          try (val output = exchange.getResponseBody()) {
            output.write(body);
          }
        });
    server.start();
    try {
      val provider =
          provider(
              URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/token"),
              closedAddress());

      // When
      val failure = assertThrows(TrellisException.class, () -> provider.exchange(EXCHANGE));

      // Then
      assertEquals(IdentityErrorCode.OAUTH_PROVIDER_UNAVAILABLE, failure.errorCode());
    } finally {
      server.stop(0);
    }
  }

  static Stream<Arguments> tokenErrors() {
    val unreadable = "unreadable_error_response";
    val rejected = IdentityErrorCode.OAUTH_SIGN_IN_REJECTED;
    val unavailable = IdentityErrorCode.OAUTH_PROVIDER_UNAVAILABLE;
    return Stream.of(
        arguments(400, error("invalid_grant"), rejected, "invalid_grant"),
        arguments(400, error("invalid_request"), rejected, "invalid_request"),
        arguments(400, error("invalid_client"), unavailable, "invalid_client"),
        arguments(401, error("invalid_client"), unavailable, "invalid_client"),
        arguments(401, error("invalid_grant"), unavailable, "invalid_grant"),
        arguments(403, error("invalid_request"), unavailable, "invalid_request"),
        arguments(400, "", unavailable, unreadable),
        arguments(400, "{\"error\":", unavailable, unreadable),
        arguments(401, "<html>Unauthorized</html>", unavailable, unreadable),
        arguments(401, "", unavailable, unreadable),
        arguments(401, "{\"message\":\"no\"}", unavailable, unreadable),
        arguments(401, error("invalid_client\\r\\nforged entry"), unavailable, unreadable),
        arguments(400, error("a".repeat(65)), unavailable, unreadable),
        arguments(
            400,
            "{\"error\":\"invalid_grant\",\"pad\":\"" + "x".repeat(5000) + "\"}",
            unavailable,
            unreadable),
        arguments(500, error("invalid_grant"), unavailable, unreadable));
  }

  @ParameterizedTest
  @MethodSource("tokenErrors")
  void logsOnlyThePlainErrorCodeOfAnErrorAnswer(
      final int status, final String answer, final IdentityErrorCode expected, final String logged)
      throws IOException {
    // Given
    val body = answer.getBytes(StandardCharsets.UTF_8);
    val server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/token",
        exchange -> {
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
          try (val output = exchange.getResponseBody()) {
            output.write(body);
          }
        });
    server.start();
    val logger = (Logger) LoggerFactory.getLogger(GoogleSignInProvider.class);
    val appender = new ListAppender<ILoggingEvent>();
    appender.start();
    logger.addAppender(appender);
    try {
      val provider =
          provider(
              URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/token"),
              closedAddress());

      // When
      val failure = assertThrows(TrellisException.class, () -> provider.exchange(EXCHANGE));

      // Then
      assertEquals(expected, failure.errorCode());
      assertEquals(1, appender.list.size());
      val message = appender.list.get(0).getFormattedMessage();
      assertTrue(message.endsWith(": " + logged), message);
    } finally {
      logger.detachAppender(appender);
      server.stop(0);
    }
  }

  private static String error(final String code) {
    return "{\"error\":\"" + code + "\",\"error_description\":\"echoed code\"}";
  }

  private static GoogleSignInProvider provider(final URI tokenUri, final URI jwkSetUri) {
    return new GoogleSignInProvider(
        new GoogleSignInProperties(
            "client",
            "secret",
            List.of("http://localhost/callback"),
            "https://accounts.google.com",
            URI.create("http://localhost/authorize"),
            tokenUri,
            jwkSetUri,
            Duration.ofSeconds(2),
            Duration.ofSeconds(2)));
  }

  private static URI closedAddress() throws IOException {
    try (val socket = new ServerSocket(0)) {
      return URI.create("http://127.0.0.1:" + socket.getLocalPort() + "/closed");
    }
  }

  private static String encode(final String json) {
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }
}
