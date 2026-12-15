package io.trellis.identity.infrastructure.security;

import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.security.Permission;
import io.trellis.identity.api.security.IdentityRoles;
import io.trellis.identity.application.port.RoleGrantStore;
import io.trellis.platform.security.authz.AudiencePermissionResolver;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * What a preview audience may do is what its role may do, read from {@code role_permission}: the
 * same answer as for a real learner, with no second list to keep in step.
 */
@Component
@RequiredArgsConstructor
public final class RoleAudiencePermissions implements AudiencePermissionResolver {
  private final RoleGrantStore grants;

  @Override
  public Set<Permission> permissionsOf(final PreviewAudience audience) {
    return switch (audience) {
      case LEARNER -> grants.permissionsForRoles(Set.of(IdentityRoles.LEARNER));
      // The administrator's read-only instructor lens arrives with P5b; until then it holds
      // nothing.
      case INSTRUCTOR -> Set.of();
    };
  }
}
