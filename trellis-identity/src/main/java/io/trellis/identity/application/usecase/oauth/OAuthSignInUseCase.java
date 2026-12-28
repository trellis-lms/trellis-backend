package io.trellis.identity.application.usecase.oauth;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.application.port.SignInProvider;
import io.trellis.identity.application.port.SignInProvider.CodeExchange;
import io.trellis.identity.application.support.OAuthGate;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.application.view.OAuthSignInOutcome;
import io.trellis.identity.application.view.ProviderIdentity;
import io.trellis.identity.domain.session.SessionClientMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Exchanges an authorization code for a session. The provider is called here, with no transaction
 * open; {@link ResolveOAuthSignInUseCase} then decides and writes in one transaction.
 */
@Service
@RequiredArgsConstructor
public class OAuthSignInUseCase {
  private final OAuthGate gate;
  private final SignInProvider signInProvider;
  private final ResolveOAuthSignInUseCase resolveSignIn;

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Observed(name = "identity.oauth-sign-in")
  public IssuedSession execute(
      final RequestContext ctx,
      final CodeExchange exchange,
      final SessionClientMetadata clientMetadata) {
    gate.requireAvailable();
    gate.requireAllowedRedirect(exchange.redirectUri());

    final ProviderIdentity identity = signInProvider.exchange(exchange);
    if (!identity.emailVerified()) {
      throw IdentityErrors.oauthEmailNotVerified();
    }

    return switch (resolve(ctx, identity, clientMetadata)) {
      case OAuthSignInOutcome.SignedIn signedIn -> signedIn.session();
      case OAuthSignInOutcome.LinkRequired link ->
          throw IdentityErrors.oauthLinkRequired(link.linkToken(), link.email(), link.expiresAt());
    };
  }

  private OAuthSignInOutcome resolve(
      final RequestContext ctx,
      final ProviderIdentity identity,
      final SessionClientMetadata clientMetadata) {
    try {
      return resolveSignIn.execute(ctx, identity, clientMetadata);
    } catch (final DuplicateKeyException lostRace) {
      // Another first sign-in of the same person committed first; this time its rows are found.
      return resolveSignIn.execute(ctx, identity, clientMetadata);
    }
  }
}
