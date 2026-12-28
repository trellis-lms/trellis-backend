package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.common.id.EntityIds;
import io.trellis.identity.application.port.ExternalIdentityRepository;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.application.support.NativeActors;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.DelegatedUserResolver;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

/**
 * Resolves the decimal user id a service credential acts for. The account must exist and be active
 * on every path; what it may do then depends on how it signs in: a native account keeps its
 * defaults, an external user holds no role the service could not read from a token, and an external
 * service is never delegated to.
 */
@Component
@RequiredArgsConstructor
final class InternalUserResolver implements DelegatedUserResolver {

  private static final String INVALID_USER = "Invalid delegated user";

  private final UserRepository userRepository;
  private final ExternalIdentityRepository externalIdentities;
  private final NativeActors nativeActors;

  @Override
  public Actor.UserActor resolve(final String userId) {
    final Long id = parse(userId);

    final User user = userRepository.userById(id).orElseThrow(this::invalidUser);
    if (user.status() != UserStatus.ACTIVE) {
      throw invalidUser();
    }

    // A login email marks a first-party account, including one that signs in with Google (ADR
    // 0025).
    // A principal provisioned from an external token keeps its email on user_identity only.
    final Optional<UserType> externalKind =
        user.email() == null ? externalIdentities.externalIdentityKind(id) : Optional.empty();
    if (externalKind.isEmpty()) {
      return nativeActors.of(user);
    }

    // A service credential cannot supply JWT roles or direct permissions for an external user.
    if (externalKind.orElseThrow() == UserType.SERVICE) {
      throw invalidUser();
    }
    return new Actor.UserActor(user.id().toString(), Set.of(), Set.of(), IdentityOrigin.OIDC);
  }

  private Long parse(final String userId) {
    try {
      return EntityIds.parse(userId);
    } catch (IllegalArgumentException malformed) {
      throw invalidUser();
    }
  }

  private BadCredentialsException invalidUser() {
    return new BadCredentialsException(INVALID_USER);
  }
}
