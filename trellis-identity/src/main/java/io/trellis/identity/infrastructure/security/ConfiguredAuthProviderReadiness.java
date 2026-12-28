package io.trellis.identity.infrastructure.security;

import io.trellis.identity.GoogleSignInProperties;
import io.trellis.identity.application.port.AuthProviderReadiness;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Google sign-in works only with a client of its own (ADR 0025). */
@Component
@RequiredArgsConstructor
class ConfiguredAuthProviderReadiness implements AuthProviderReadiness {
  private final GoogleSignInProperties google;

  @Override
  public boolean isGoogleConfigured() {
    return google.configured();
  }
}
