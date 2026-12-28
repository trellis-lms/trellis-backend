package io.trellis.identity.application.support;

import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.SignInProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** What every step of an external sign-in checks before it does anything. */
@Component
@RequiredArgsConstructor
public class OAuthGate {
  private final SignInMethods signInMethods;
  private final SignInProvider signInProvider;

  public void requireAvailable() {
    switch (signInMethods.googleAvailability()) {
      case SWITCHED_OFF -> throw IdentityErrors.authMethodDisabled();
      case NOT_CONFIGURED -> throw IdentityErrors.authProviderNotConfigured();
      case AVAILABLE -> {}
    }
  }

  public void requireAllowedRedirect(final String redirectUri) {
    if (!signInProvider.allowsRedirectUri(redirectUri)) {
      throw IdentityErrors.oauthRedirectUriNotAllowed();
    }
  }
}
