package io.trellis.identity.application.support;

import io.trellis.common.context.Actor;
import io.trellis.common.context.IdentityOrigin;
import io.trellis.identity.IdentityProperties;
import io.trellis.identity.api.error.IdentityMessages;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.domain.user.UserType;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Builds the actor of a native account. Native people hold only the configured default roles and
 * service accounts none; their other permissions come from role grants resolved at authorization
 * time.
 */
@Component
public class NativeActors {
  private final Set<String> defaultRoles;

  public NativeActors(final IdentityProperties identityProperties) {
    // Built once: every authenticated request shares one immutable set instead of copying it.
    this.defaultRoles = requireValid(identityProperties.defaultRoles());
  }

  public Actor.UserActor of(final User user) {
    return of(user, null);
  }

  /**
   * @param loginSessionId the login the request authenticated with; null where there is none, such
   *     as an ended session named only in an error
   */
  public Actor.UserActor of(final User user, final Long loginSessionId) {
    // A machine neither studies nor teaches: a service account keeps only its stored grants (D1).
    final Set<String> roles = user.type() == UserType.SERVICE ? Set.of() : defaultRoles;

    return new Actor.UserActor(
        user.id().toString(), roles, Set.of(), IdentityOrigin.NATIVE, loginSessionId);
  }

  private static Set<String> requireValid(final List<String> roles) {
    if (roles == null || roles.isEmpty()) {
      throw new IllegalStateException(IdentityMessages.DEFAULT_ROLES_EMPTY);
    }
    if (roles.stream().anyMatch(role -> role == null || role.isBlank())) {
      throw new IllegalStateException(IdentityMessages.DEFAULT_ROLES_BLANK_ENTRY);
    }
    return Set.copyOf(roles);
  }
}
