package io.trellis.platform.security.authz;

import io.trellis.common.preview.PreviewAudience;
import io.trellis.common.security.Permission;
import java.util.Set;

/**
 * Which permissions an audience holds: what a preview through that audience can at most allow. The
 * seam between the platform's lens rule and the store that maps audiences to roles; identity
 * implements it from {@code role_permission}, so there is no second list of what a learner may do.
 */
@FunctionalInterface
public interface AudiencePermissionResolver {
  Set<Permission> permissionsOf(PreviewAudience audience);
}
