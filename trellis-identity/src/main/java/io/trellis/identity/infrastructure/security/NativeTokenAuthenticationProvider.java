package io.trellis.identity.infrastructure.security;

import io.trellis.identity.application.port.TokenCodec;
import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.domain.token.TokenType;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.ActorBearerAuthenticationToken;
import java.time.Clock;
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
  private final NativeActors nativeActors;
  private final Clock clock;

  @Override
  public Authentication authenticate(Authentication authentication) {
    String token = ((BearerTokenAuthenticationToken) authentication).getToken();

    if (!tokens.isType(token, TokenType.ACCESS)) {
      return null;
    }

    final User user =
        userSessions
            .userByActiveAccessToken(tokens.hash(token), clock.instant())
            .orElseThrow(() -> new NativeTokenRejectedException());

    if (user.status() == UserStatus.DISABLED) {
      throw new DisabledException(INVALID_BEARER);
    }

    if (user.status() != UserStatus.ACTIVE) {
      throw new NativeTokenRejectedException();
    }

    return new ActorBearerAuthenticationToken(nativeActors.of(user));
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
  public boolean supports(Class<?> authentication) {
    return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
  }
}
