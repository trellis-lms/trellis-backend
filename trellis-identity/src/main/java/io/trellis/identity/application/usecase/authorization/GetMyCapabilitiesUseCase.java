package io.trellis.identity.application.usecase.authorization;

import io.micrometer.observation.annotation.Observed;
import io.trellis.common.context.Actor;
import io.trellis.common.context.RequestContext;
import io.trellis.common.error.ForbiddenException;
import io.trellis.common.error.UnauthenticatedException;
import io.trellis.common.security.Permission;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.mapper.CapabilitiesMapper;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.identity.application.support.CapabilityScopeParser;
import io.trellis.identity.application.support.ResourceRoleRegistry;
import io.trellis.identity.application.view.MyCapabilitiesView;
import io.trellis.platform.security.authz.GrantSubject;
import io.trellis.platform.security.authz.PermissionResolver;
import io.trellis.platform.security.authz.ResourceRelationship;
import java.time.Clock;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reports the caller's capabilities without treating an administrator as a resource owner. */
@Service
@RequiredArgsConstructor
public class GetMyCapabilitiesUseCase {
  private final CapabilityScopeParser scopeParser;
  private final PermissionResolver permissionResolver;
  private final RoleGrantStore roleGrantStore;
  private final ResourceRoleRegistry resourceRoles;
  private final Clock clock;

  @Transactional(readOnly = true)
  @Observed(name = "identity.capabilities.get")
  public MyCapabilitiesView execute(final RequestContext ctx, final String scopeValue) {
    if (ctx.actor() instanceof Actor.AnonymousActor) {
      throw new UnauthenticatedException();
    }
    if (!(ctx.actor() instanceof Actor.UserActor)) {
      throw new ForbiddenException();
    }
    final ResourceScope scope = scopeParser.parse(scopeValue);
    final Set<Permission> permissions = permissionResolver.permissionsOf(ctx.actor(), scope);
    final GrantSubject subject = GrantSubject.of(ctx.actor(), clock.instant()).orElseThrow();
    final ResourceRelationship relationship =
        resourceRoles.relationshipOf(roleGrantStore.rolesAtScope(subject, scope));
    return CapabilitiesMapper.toMyCapabilitiesView(scope, permissions, relationship);
  }
}
