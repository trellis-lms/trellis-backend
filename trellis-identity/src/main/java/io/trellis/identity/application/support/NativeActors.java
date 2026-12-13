package io.trellis.identity.application.support;

import io.trellis.common.context.Actor;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.domain.user.User;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Builds the actor of a native account. Native users hold only the configured default role; their
 * other permissions come from role grants resolved at authorization time.
 */
@Component
@RequiredArgsConstructor
public class NativeActors {
  private final IdentityProperties identityProperties;

  public Actor.UserActor of(final User user) {
    return new Actor.UserActor(
        user.id().toString(), Set.of(identityProperties.defaultRole()), Set.of());
  }
}
