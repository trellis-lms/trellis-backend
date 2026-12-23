package io.trellis.identity.api.security;

import java.util.Set;

/**
 * Permissions only an automated program may hold. A module registers its own as a bean. A role that
 * carries one cannot be granted to a person, and contributes nothing to a person who holds it
 * anyway, through an older grant or an identity provider's token.
 */
@FunctionalInterface
public interface ServiceOnlyPermissions {
  Set<String> codes();
}
