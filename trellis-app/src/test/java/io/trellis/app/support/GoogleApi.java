package io.trellis.app.support;

import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Drives Google sign-in over HTTP as the BFF would, against {@link FakeGoogle}. */
@RequiredArgsConstructor
public class GoogleApi {
  public static final String NONCE = "nonce-0123456789abcdef";
  public static final String VERIFIER = "verifier-0123456789-0123456789-0123456789abc";

  private static final String OAUTH = "/api/auth/oauth";
  private static final SecureRandom ADDRESSES = new SecureRandom();

  private final TestApiClient http;
  private final JdbcClient jdbc;
  private final FakeGoogle google;

  /** The administrator switch; the settings row is shared by every test of the context. */
  public void enabled(final boolean enabled) {
    jdbc.sql("UPDATE auth_method_setting SET google_enabled = :enabled")
        .param("enabled", enabled)
        .update();
  }

  public HttpResponse<String> authorization(final int port, final String redirectUri)
      throws Exception {
    return post(
        port,
        "/authorization",
        Map.of(
            "redirectUri",
            redirectUri,
            "state",
            "state-0123456789abcdef",
            "nonce",
            NONCE,
            "codeChallenge",
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"));
  }

  public HttpResponse<String> signIn(final int port, final FakeGoogle.Person person)
      throws Exception {
    return exchange(port, google.code(person, NONCE, VERIFIER));
  }

  public HttpResponse<String> exchange(final int port, final String code) throws Exception {
    return exchange(port, code, FakeGoogle.REDIRECT_URI);
  }

  public HttpResponse<String> exchange(final int port, final String code, final String redirectUri)
      throws Exception {
    return post(
        port,
        "/sign-in",
        Map.of(
            "code", code,
            "codeVerifier", VERIFIER,
            "nonce", NONCE,
            "redirectUri", redirectUri));
  }

  public HttpResponse<String> link(final int port, final String linkToken, final String password)
      throws Exception {
    return post(port, "/link", Map.of("linkToken", linkToken, "password", password));
  }

  /** An address of its own, so these calls do not spend the quota other tests share. */
  private HttpResponse<String> post(final int port, final String path, final Object body)
      throws Exception {
    val address = "10." + ADDRESSES.nextInt(256) + "." + ADDRESSES.nextInt(256) + ".7";
    return http.request(
        port, HttpMethod.POST.name(), OAUTH + path, null, body, Map.of("X-Forwarded-For", address));
  }
}
