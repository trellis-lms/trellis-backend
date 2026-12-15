package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.platform.security.DelegatedUserResolver;
import io.trellis.platform.security.jwt.OidcPrincipalIdEncoder;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
final class InternalUserResolver implements DelegatedUserResolver {

  private static final String INVALID_USER = "Invalid delegated user";

  private final UserRepository userRepository;
  private final ExternalIdentityRepository externalIdentities;
  private final NativeActors nativeActors;

  @Override
  public Actor.UserActor resolve(final String userId) {
    if (OidcPrincipalIdEncoder.isUserId(userId)) {
      // A service credential cannot supply JWT roles or direct permissions.
      return new Actor.UserActor(userId, Set.of(), Set.of(), IdentityOrigin.OIDC);
    }

    final Long nativeUserId;

    try {
      nativeUserId = EntityIds.parse(userId);
    } catch (IllegalArgumentException error) {
      throw new BadCredentialsException(INVALID_USER);
    }

    final User user =
        userRepository
            .userById(nativeUserId)
            .orElseThrow(() -> new BadCredentialsException(INVALID_USER));

    if (user.status() != UserStatus.ACTIVE) {
      throw new BadCredentialsException(INVALID_USER);
    }

    // An external principal also has a decimal id, but must never inherit the native default roles
    // through this header; until phase L3 it is addressed by its encoded id.
    if (externalIdentities.hasExternalIdentity(nativeUserId)) {
      throw new BadCredentialsException(INVALID_USER);
    }

    return nativeActors.of(user);
  }
}
