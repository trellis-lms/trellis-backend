package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.AuthMethodSettingsRepository;
import io.trellis.identity.application.port.AuthProviderReadiness;
import io.trellis.identity.application.port.SignInProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What every step of an external sign-in checks before it does anything. */
@Component
@RequiredArgsConstructor
public class OAuthGate {
  private final AuthMethodSettingsRepository authMethodSettings;
  private final AuthProviderReadiness providerReadiness;
  private final SignInProvider signInProvider;

  public void requireAvailable() {
    if (!authMethodSettings.currentMethods().google()) {
      throw IdentityErrors.authMethodDisabled();
    }
    if (!providerReadiness.isGoogleConfigured()) {
      throw IdentityErrors.authProviderNotConfigured();
    }
  }

  public void requireAllowedRedirect(final String redirectUri) {
    if (!signInProvider.allowsRedirectUri(redirectUri)) {
      throw IdentityErrors.oauthRedirectUriNotAllowed();
    }
  }
}
