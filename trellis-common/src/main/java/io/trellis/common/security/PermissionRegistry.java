package io.trellis.common.security;

import java.util.Map;
import java.util.Set;

/**
 * The permissions declared by {@link PermissionCatalog} classes, each mapped to its owning module.
 * Used to fail fast at startup when code or configuration names a permission nobody declared, and
 * to expose the supported permission catalog to administration clients.
 */
public interface PermissionRegistry {
  Map<Permission, String> modules();

  default Set<Permission> all() {
    return modules().keySet();
  }

  default boolean isDeclared(final Permission permission) {
    return modules().containsKey(permission);
  }
}
