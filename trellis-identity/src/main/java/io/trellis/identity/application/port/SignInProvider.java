package io.trellis.identity.application.port;

import io.trellis.identity.application.view.ProviderIdentity;
import java.net.URI;
import java.util.Set;

/**
 * The first-party external sign-in provider (ADR 0025): the backend holds its client credentials,
 * the BFF holds state, nonce and the PKCE verifier.
 */
public interface SignInProvider {

  /** Every spelling of the provider's issuer a token may carry. */
  Set<String> issuers();

  boolean allowsRedirectUri(String redirectUri);

  URI authorizationUrl(AuthorizationRequest request);

  /**
   * Exchanges the code and verifies the ID token. Network calls: never call it inside a
   * transaction.
   *
   * @throws io.trellis.common.error.TrellisException when the code or token is refused, or the
   *     provider cannot be reached
   */
  ProviderIdentity exchange(CodeExchange exchange);

  record AuthorizationRequest(
      String redirectUri, String state, String nonce, String codeChallenge) {}

  record CodeExchange(String code, String codeVerifier, String nonce, String redirectUri) {
    /** Leaves the code and verifier out of any log line. */
    @Override
    public String toString() {
      return "CodeExchange[redirectUri=" + redirectUri + "]";
    }
  }
}
