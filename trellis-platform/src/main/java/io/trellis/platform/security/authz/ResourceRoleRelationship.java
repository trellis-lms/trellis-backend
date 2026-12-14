package io.trellis.platform.security.authz;

import io.trellis.common.validation.Checks;
import io.trellis.platform.error.PlatformMessages;

/**
 * A business module's declaration that a system role, granted at one resource by that resource's
 * own lifecycle, means a {@link ResourceRelationship}. Modules publish these as beans; identity
 * builds one lookup from them at startup and uses it both to report relationships and to decide
 * which roles {@link ResourceGrantWriter} may assign.
 */
public record ResourceRoleRelationship(String role, ResourceRelationship relationship) {
  public ResourceRoleRelationship {
    Checks.notBlank(role, PlatformMessages.Fields.ROLE);
    if (Checks.notNull(relationship, PlatformMessages.Fields.RELATIONSHIP)
        == ResourceRelationship.NONE) {
      throw new IllegalArgumentException(PlatformMessages.RELATIONSHIP_NONE_IS_NOT_A_ROLE);
    }
  }
}
