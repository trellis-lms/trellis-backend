package io.trellis.identity.infrastructure.security;

import io.trellis.common.error.TrellisException;
import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.application.support.SessionConcurrencyPolicy;
import io.trellis.identity.domain.session.ActiveAccessSession;
import io.trellis.identity.domain.session.EndedAccessSession;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.ActorBearerAuthenticationToken;
import io.trellis.platform.security.SessionAuthenticationException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.stereotype.Component;

/** Resolves native opaque access tokens; non-native bearer tokens are left for the JWT provider. */
@Component
@RequiredArgsConstructor
public class NativeTokenAuthenticationProvider implements AuthenticationProvider {
  private static final String INVALID_BEARER = "Invalid bearer token";

  private final UserSessionRepository userSessions;
  private final TokenCodec tokens;
  private final SessionConcurrencyPolicy sessionConcurrencyPolicy;
  private final NativeActors nativeActors;
  private final Clock clock;

  @Override
  public Authentication authenticate(final Authentication authentication) {
    final String token = ((BearerTokenAuthenticationToken) authentication).getToken();

    if (!tokens.isType(token, TokenType.ACCESS)) {
      return null;
    }

    final String tokenHash = tokens.hash(token);
    final Instant now = clock.instant();
    final Optional<ActiveAccessSession> activeSession =
        userSessions.findActiveAccessSession(tokenHash, now);
    if (activeSession.isEmpty()) {
      throw rejectInactiveToken(tokenHash, now);
    }

    final User user = activeSession.orElseThrow().user();
    if (user.status() == UserStatus.DISABLED) {
      throw new DisabledException(INVALID_BEARER);
    }

    if (user.status() != UserStatus.ACTIVE) {
      throw new NativeTokenRejectedException();
    }

    final ActiveAccessSession session = activeSession.orElseThrow();
    return new ActorBearerAuthenticationToken(
        nativeActors.of(user, session.sessionId()), session.accessExpiresAt());
  }

  /**
   * Tells a token of an ended session apart from an unknown one only when the policy has a specific
   * answer for it, such as {@code SESSION_REPLACED}; the account becomes the audited actor.
   */
  private AccountStatusException rejectInactiveToken(final String tokenHash, final Instant now) {
    final Optional<EndedAccessSession> ended = userSessions.findEndedAccessSession(tokenHash, now);
    if (ended.isEmpty()) {
      return new NativeTokenRejectedException();
    }
    final EndedAccessSession session = ended.orElseThrow();
    final Optional<TrellisException> specific =
        sessionConcurrencyPolicy.endedSessionRejection(session.endReason());
    if (specific.isEmpty()) {
      return new NativeTokenRejectedException();
    }
    final TrellisException rejection = specific.orElseThrow();
    return new SessionAuthenticationException(
        rejection.errorCode(), nativeActors.of(session.user()), rejection.getMessage());
  }

  /**
   * A terminal rejection prevents ProviderManager from retrying native credentials against OIDC.
   */
  private static final class NativeTokenRejectedException extends AccountStatusException {
    private static final long serialVersionUID = 1L;

    private NativeTokenRejectedException() {
      super(INVALID_BEARER);
    }
  }

  @Override
  public boolean supports(final Class<?> authentication) {
    return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
  }
}
