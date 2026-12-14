package io.trellis.identity.application.port;

import io.trellis.common.page.CursorPage;
import io.trellis.common.security.Permission;
import io.trellis.common.security.ResourceScope;
import io.trellis.platform.security.authz.GrantSubject;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Instant;
import java.util.Set;

/** Persistence port for role mappings and scoped grants. */
public interface RoleGrantStore {
  Set<Permission> permissionsForRoles(Set<String> roles);

  Set<Permission> permissionsForSubject(GrantSubject subject, ResourceScope scope);

  /** Active system roles granted at this exact scope, excluding global grants. */
  Set<String> rolesAtScope(GrantSubject subject, ResourceScope scope);

  RoleGrant grant(
      GrantSubjectType subjectType,
      String subjectId,
      String role,
      ResourceScope scope,
      Instant grantedAt,
      String grantedBy,
      Instant expiresAt);

  boolean revoke(long id);

  CursorPage<RoleGrant> page(RoleGrantFilter filter, String after, int limit);
}
