package io.trellis.identity.infrastructure.client;

import java.io.Serial;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;

/** An error status from the token endpoint, with whether it can be a refusal of the grant. */
final class TokenEndpointFailure extends OAuth2AuthorizationException {
  @Serial private static final long serialVersionUID = 1L;

  private final boolean grantRefusal;

  TokenEndpointFailure(final OAuth2Error error, final boolean grantRefusal) {
    super(error);
    this.grantRefusal = grantRefusal;
  }

  boolean grantRefusal() {
    return grantRefusal;
  }
}
