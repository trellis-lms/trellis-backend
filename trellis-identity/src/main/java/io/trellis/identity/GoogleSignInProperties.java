package io.trellis.identity;

import io.trellis.identity.api.error.IdentityMessages;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;

/** The OAuth client of direct Google sign-in (ADR 0025). */
@Getter
@Accessors(fluent = true)
@NoArgsConstructor
@AllArgsConstructor
public final class GoogleSignInProperties implements InitializingBean {

  @Value("${trellis.identity.google.client-id:}")
  private String clientId;

  @Value("${trellis.identity.google.client-secret:}")
  private String clientSecret;

  @Value("${trellis.identity.google.redirect-uris:}")
  private List<String> redirectUris;

  @Value("${trellis.identity.google.issuer-uri:https://accounts.google.com}")
  private String issuerUri;

  @Value(
      "${trellis.identity.google.authorization-uri:https://accounts.google.com/o/oauth2/v2/auth}")
  private URI authorizationUri;

  @Value("${trellis.identity.google.token-uri:https://oauth2.googleapis.com/token}")
  private URI tokenUri;

  @Value("${trellis.identity.google.jwk-set-uri:https://www.googleapis.com/oauth2/v3/certs}")
  private URI jwkSetUri;

  @Value("${trellis.identity.google.connect-timeout:PT5S}")
  private Duration connectTimeout;

  @Value("${trellis.identity.google.read-timeout:PT10S}")
  private Duration readTimeout;

  public boolean configured() {
    return !clientId.isBlank() && !clientSecret.isBlank() && !redirectUris.isEmpty();
  }

  /** A half-configured client would fail only when a person tries to sign in, so fail now. */
  @Override
  public void afterPropertiesSet() {
    if (clientId.isBlank() != clientSecret.isBlank()) {
      throw new IllegalStateException(IdentityMessages.GOOGLE_CLIENT_INCOMPLETE);
    }
    if (!clientId.isBlank() && redirectUris.stream().allMatch(String::isBlank)) {
      throw new IllegalStateException(IdentityMessages.GOOGLE_REDIRECT_URIS_MISSING);
    }
  }
}
