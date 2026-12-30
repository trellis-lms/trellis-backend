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
  default Set<Permission> permissionsForRoles(final Set<String> roles) {
    return permissionsForRoles(roles, Set.of());
  }

  /**
   * @param withheld a role that carries any of these permission codes contributes nothing
   */
  Set<Permission> permissionsForRoles(Set<String> roles, Set<String> withheld);

  default Set<Permission> permissionsForSubject(
      final GrantSubject subject, final ResourceScope scope) {
    return permissionsForSubject(subject, scope, Set.of());
  }

  /**
   * @param withheld a role that carries any of these permission codes contributes nothing
   */
  Set<Permission> permissionsForSubject(
      GrantSubject subject, ResourceScope scope, Set<String> withheld);

  /** Active system roles granted at this exact scope, excluding global grants. */
  Set<String> rolesAtScope(GrantSubject subject, ResourceScope scope);

  /**
   * @param subjectType the holder's type, only echoed in the returned grant: it is derived from
   *     {@code users.type} and never stored on the grant
   */
  RoleGrant grant(
      Long userId,
      GrantSubjectType subjectType,
      String role,
      ResourceScope scope,
      Instant grantedAt,
      String grantedBy,
      Instant expiresAt);

  boolean revoke(long id);

  /**
   * Remembers whose global role is about to be revoked; call before {@link #revoke(long)}. A scoped
   * grant records nothing.
   */
  void recordRemoval(long grantId, Instant removedAt, String removedBy);

  /**
   * Whether an administrator took this global role from the person: revoked it, or ended it with a
   * grant that has expired.
   */
  boolean wasRemoved(Long userId, String role, Instant asOf);

  CursorPage<RoleGrant> page(RoleGrantFilter filter, String after, int limit);
}
