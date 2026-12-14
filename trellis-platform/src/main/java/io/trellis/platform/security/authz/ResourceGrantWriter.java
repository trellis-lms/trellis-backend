package io.trellis.platform.security.authz;

import io.trellis.common.context.RequestContext;
import io.trellis.common.security.ResourceScope;

/**
 * Internal lifecycle seam for assigning a system role in the resource's existing transaction.
 * Callers must authorize the resource operation first; this is not a grant-administration API.
 *
 * <p>Implementations accept only roles a module registered as {@link ResourceRoleRelationship}
 * (resource-lifecycle roles such as an owner) and never the global scope, so a defect in a caller
 * cannot assign an administrative role or a platform-wide grant. Anything else throws {@link
 * IllegalArgumentException}.
 */
public interface ResourceGrantWriter {
  void grantSystemRole(RequestContext ctx, GrantSubject subject, String role, ResourceScope scope);
}
