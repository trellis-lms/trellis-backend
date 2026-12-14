package io.trellis.platform.security.authz;

import java.util.Objects;

/**
 * A business module's declaration that a system role, granted at one resource by that resource's
 * own lifecycle, means a {@link ResourceRelationship}. Modules publish these as beans; identity
 * builds one lookup from them at startup and uses it both to report relationships and to decide
 * which roles {@link ResourceGrantWriter} may assign.
 */
public record ResourceRoleRelationship(String role, ResourceRelationship relationship) {
  public ResourceRoleRelationship {
    Objects.requireNonNull(role, "role");
    if (role.isBlank()) {
      throw new IllegalArgumentException("role must not be blank");
    }
    if (Objects.requireNonNull(relationship, "relationship") == ResourceRelationship.NONE) {
      throw new IllegalArgumentException("NONE is the absence of a relationship, not a role");
    }
  }
}
