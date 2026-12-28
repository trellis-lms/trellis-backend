package io.trellis.app.support;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.val;

/** An in-process identity provider: a token endpoint and a key set signed by a test key. */
public final class FakeGoogle implements AutoCloseable {
  public static final String ISSUER = "https://accounts.google.com";
  public static final String CLIENT_ID = "fake-client.example.test";
  public static final String CLIENT_SECRET = "fake-client-secret-for-tests";
  public static final String REDIRECT_URI = "http://localhost:3000/api/auth/oauth";

  private final RSAKey key = key();
  private final RSAKey strangerKey = key();
  private final Map<String, Grant> grants = new ConcurrentHashMap<>();
  private final HttpServer server;
  private volatile boolean down;
  private volatile boolean secretRejected;

  public FakeGoogle() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/certs", exchange -> respond(exchange, 200, new JWKSet(key.toPublicJWK()).toString()));
    server.createContext("/token", this::token);
    server.start();
  }

  public String uri(final String path) {
    return "http://127.0.0.1:" + server.getAddress().getPort() + path;
  }

  /** A code that answers with a valid ID token of this person and nonce, once. */
  public String code(final Person person, final String nonce, final String codeVerifier) {
    return code(person, nonce, codeVerifier, claims -> {}, false);
  }

  public String code(
      final Person person,
      final String nonce,
      final String codeVerifier,
      final Consumer<JWTClaimsSet.Builder> tamper,
      final boolean signedByStranger) {
    val claims =
        new JWTClaimsSet.Builder()
            .issuer(ISSUER)
            .audience(CLIENT_ID)
            .subject(person.subject())
            .issueTime(Date.from(Instant.now()))
            .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
            .claim("nonce", nonce)
            .claim("email", person.email())
            .claim("email_verified", person.emailVerified())
            .claim("name", person.name());
    tamper.accept(claims);
    val code = "code-" + UUID.randomUUID();
    grants.put(
        code, new Grant(sign(claims.build(), signedByStranger ? strangerKey : key), codeVerifier));
    return code;
  }

  public void down(final boolean unavailable) {
    this.down = unavailable;
  }

  /** Answers as it would if the configured client secret were wrong. */
  public void secretRejected(final boolean rejected) {
    this.secretRejected = rejected;
  }

  @Override
  public void close() {
    server.stop(0);
  }

  private void token(final HttpExchange exchange) throws IOException {
    val form =
        Arrays.stream(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
                    .split("&"))
            .map(pair -> pair.split("=", 2))
            .collect(Collectors.toMap(pair -> pair[0], pair -> decode(pair[1])));
    if (down) {
      respond(exchange, 503, "{\"error\":\"temporarily_unavailable\"}");
      return;
    }
    if (secretRejected
        || !CLIENT_ID.equals(form.get("client_id"))
        || !CLIENT_SECRET.equals(form.get("client_secret"))) {
      respond(exchange, 401, "{\"error\":\"invalid_client\"}");
      return;
    }
    val grant = grants.remove(form.get("code"));
    if (grant == null || !grant.codeVerifier().equals(form.get("code_verifier"))) {
      respond(exchange, 400, "{\"error\":\"invalid_grant\"}");
      return;
    }
    respond(
        exchange,
        200,
        "{\"access_token\":\"provider-access\",\"token_type\":\"Bearer\",\"expires_in\":3600,"
            + "\"id_token\":\""
            + grant.idToken()
            + "\"}");
  }

  private static String sign(final JWTClaimsSet claims, final RSAKey signingKey) {
    try {
      // The stranger claims the published key id, so only the signature gives it away.
      val token =
          new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("fake").build(), claims);
      token.sign(new RSASSASigner(signingKey));
      return token.serialize();
    } catch (JOSEException error) {
      throw new IllegalStateException(error);
    }
  }

  private static RSAKey key() {
    try {
      return new RSAKeyGenerator(2048).keyID("fake").generate();
    } catch (JOSEException error) {
      throw new IllegalStateException(error);
    }
  }

  private static String decode(final String value) {
    return URLDecoder.decode(value, StandardCharsets.UTF_8);
  }

  private static void respond(final HttpExchange exchange, final int status, final String body)
      throws IOException {
    val bytes = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, bytes.length);
    try (val output = exchange.getResponseBody()) {
      output.write(bytes);
    }
  }

  public record Person(String subject, String email, boolean emailVerified, String name) {
    public static Person random() {
      val id = UUID.randomUUID().toString();
      return new Person("subject-" + id, id + "@example.test", true, "Google person");
    }

    public static Person withEmail(final String email) {
      return new Person("subject-" + UUID.randomUUID(), email, true, "Google person");
    }
  }

  private record Grant(String idToken, String codeVerifier) {}
}
