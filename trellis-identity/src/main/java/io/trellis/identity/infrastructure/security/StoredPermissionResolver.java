package io.trellis.identity.infrastructure.security;

import io.trellis.common.context.Actor;
import io.trellis.common.security.Permission;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.port.UserRepository;
import io.trellis.identity.domain.user.UserType;
import io.trellis.platform.security.authz.DefaultAuthorizationService;
import io.trellis.platform.security.authz.GrantSubject;
import io.trellis.platform.security.authz.PermissionResolver;
import java.time.Clock;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

/**
 * Answers "which permissions does this actor hold, here?" from what this database stores.
 *
 * <p>Three sources, united: permissions the token carries outright, permissions the token's roles
 * map to, and permissions from grants stored for this subject - either global or naming this exact
 * resource. Both role paths go through {@code role_permission}, so "what can this role do" has one
 * answer whether the role arrived in a token or was granted here.
 *
 * <p>Service-only permissions are enforced here, so no path round them exists: a role that carries
 * one contributes nothing to a person, whether it came from a stored grant or from the identity
 * provider's token, and neither does such a permission named in a token. A person is what {@code
 * users.type} says, not the actor's shape: a native service account signs in as a user actor.
 *
 * <p>It is separate from {@link DefaultAuthorizationService} because the two answer different
 * questions, and only one of them is allowed to vary. The service holds the rule - deny by default,
 * system actor allowed, anonymous refused - and is final so no implementation can soften it. This
 * class only says where permissions come from, and is the piece a product swaps (one {@link
 * PermissionResolver} bean) to read its own tables or to call a policy engine.
 */
@RequiredArgsConstructor
public final class StoredPermissionResolver implements PermissionResolver {

  private final RoleGrantStore grants;
  private final UserRepository users;
  private final Set<String> serviceOnly;
  private final Clock clock;

  @Override
  public Set<Permission> permissionsOf(final Actor actor, final ResourceScope scope) {
    final Set<Permission> held = held(actor, scope, Set.of());

    // Almost nobody holds a service-only permission, so only then is the holder looked up.
    final boolean carriesServiceOnly =
        held.stream().anyMatch(permission -> serviceOnly.contains(permission.value()));
    if (!carriesServiceOnly || isService(actor)) {
      return held;
    }

    return held(actor, scope, serviceOnly);
  }

  private Set<Permission> held(
      final Actor actor, final ResourceScope scope, final Set<String> withheld) {
    final Set<Permission> permissions =
        actor.permissions().stream()
            .filter(permission -> !withheld.contains(permission.value()))
            .collect(Collectors.toCollection(HashSet::new));
    permissions.addAll(grants.permissionsForRoles(actor.roles(), withheld));
    // The system actor and an anonymous caller hold no grant, so neither reaches the store.
    GrantSubject.of(actor, clock.instant())
        .ifPresent(
            subject -> permissions.addAll(grants.permissionsForSubject(subject, scope, withheld)));
    return Set.copyOf(permissions);
  }

  private boolean isService(final Actor actor) {
    if (actor instanceof Actor.ServiceActor) {
      return true;
    }

    return GrantSubject.of(actor, clock.instant())
        .flatMap(subject -> users.userById(subject.userId()))
        .map(user -> user.type() == UserType.SERVICE)
        .orElse(false);
  }
}
