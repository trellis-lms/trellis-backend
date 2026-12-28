package io.trellis.identity.infrastructure.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
import lombok.val;
import org.junit.jupiter.api.Test;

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
