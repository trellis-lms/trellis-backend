package io.trellis.identity.application.usecase.oauth;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.RequestContext;
import io.trellis.identity.application.port.SignInProvider;
import io.trellis.identity.application.port.SignInProvider.AuthorizationRequest;
import io.trellis.identity.application.support.OAuthGate;
import io.trellis.identity.application.view.AuthorizationRedirect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Builds the provider's authorization URL; it stores nothing. */
@Service
@RequiredArgsConstructor
public class StartOAuthSignInUseCase {
  private final OAuthGate gate;
  private final SignInProvider signInProvider;

  @Observed(name = "identity.oauth-authorization")
  public AuthorizationRedirect execute(
      final RequestContext ctx, final AuthorizationRequest request) {
    gate.requireAvailable();
    gate.requireAllowedRedirect(request.redirectUri());

    return new AuthorizationRedirect(signInProvider.authorizationUrl(request).toString());
  }
}
