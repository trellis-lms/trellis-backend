package io.trellis.identity.application.usecase.oauth;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.aop.SecurityAudited;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.RateLimitedException;
import io.trellis.common.security.SecurityAction;
import io.trellis.identity.api.error.IdentityErrors;
import io.trellis.identity.api.security.IdentityRateLimitPolicies;
import io.trellis.identity.application.port.OAuthLinkRequestRepository.LinkRequest;
import io.trellis.identity.application.port.PasswordHasher;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.OAuthGate;
import io.trellis.identity.application.support.SignInGuard;
import io.trellis.identity.application.view.IssuedSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.user.EmailAddress;
import io.trellis.identity.domain.user.UserCredentials;
import io.trellis.platform.aspect.ratelimit.RateLimitEngine;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * Links a verified external identity to the account that proves itself with its password, and signs
 * it in. Hashing happens with no transaction open, as at password sign-in, and guesses draw on the
 * same per-email quota as sign-in.
 */
@Service
@RequiredArgsConstructor
public class LinkOAuthIdentityUseCase {
  private final OAuthGate gate;
  private final ClaimLinkAttemptUseCase claimLinkAttempt;
  private final RateLimitEngine rateLimits;
  private final UserRepository userRepository;
  private final PasswordHasher passwordHasher;
  private final OpenLinkedSessionUseCase openLinkedSession;

  @SecurityAudited(value = SecurityAction.LOGIN, actor = "#result.actor()")
  @Observed(name = "identity.oauth-link")
  public IssuedSession execute(
      final RequestContext ctx,
      final String linkToken,
      final String password,
      final SessionClientMetadata clientMetadata) {
    gate.requireAvailable();

    final LinkRequest request = claimLinkAttempt.execute(ctx, linkToken);
    requireSignInQuota(request.email());

    final UserCredentials verified =
        userRepository
            .credentialsByEmail(new EmailAddress(request.email()))
            .filter(credentials -> credentials.user().id().equals(request.userId()))
            .orElseThrow(IdentityErrors::oauthLinkTokenInvalid);
    if (!passwordHasher.matches(password, verified.passwordHash())) {
      throw IdentityErrors.invalidCredentials();
    }
    SignInGuard.require(verified.user());

    final Optional<String> upgradedHash =
        passwordHasher.needsRehash(verified.passwordHash())
            ? passwordHasher.tryHash(password)
            : Optional.empty();

    try {
      return openLinkedSession.execute(ctx, request, verified, upgradedHash, clientMetadata);
    } catch (final DuplicateKeyException linkedMeanwhile) {
      throw IdentityErrors.oauthLinkTokenInvalid();
    }
  }

  private void requireSignInQuota(final String email) {
    final Duration wait = rateLimits.consume(IdentityRateLimitPolicies.LOGIN, email);
    if (!wait.isZero()) {
      throw new RateLimitedException(wait);
    }
  }
}
