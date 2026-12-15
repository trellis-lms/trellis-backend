package io.trellis.identity.application.support;

import io.trellis.platform.security.authz.ResourceRelationship;
import io.trellis.platform.security.authz.ResourceRoleRelationship;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Resource-lifecycle roles declared by business modules, indexed once at startup. */
public final class ResourceRoleRegistry {
  private final Map<String, ResourceRelationship> relationshipsByRole;

  public ResourceRoleRegistry(final List<ResourceRoleRelationship> declarations) {
    this.relationshipsByRole =
        declarations.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    ResourceRoleRelationship::role, ResourceRoleRelationship::relationship));
  }

  public boolean isLifecycleRole(final String role) {
    return relationshipsByRole.containsKey(role);
  }

  /** The strongest relationship the roles imply; {@code NONE} when none is a lifecycle role. */
  public ResourceRelationship relationshipOf(final Collection<String> roles) {
    return roles.stream()
        .map(relationshipsByRole::get)
        .filter(Objects::nonNull)
        .min(Comparator.naturalOrder())
        .orElse(ResourceRelationship.NONE);
  }
}
