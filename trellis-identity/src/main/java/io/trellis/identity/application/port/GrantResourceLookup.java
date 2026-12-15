package io.trellis.identity.application.port;

import java.util.Optional;

/** Resolves existence for a scope actually used by a resource's authorization decisions. */
public interface GrantResourceLookup {
  String scopeType();

  boolean exists(final String resourceId);

  /**
   * The permission that lets a caller start a preview of one resource of this scope, or empty when
   * the scope cannot be previewed. The owning module names it because identity cannot depend on the
   * module that defines the permission.
   */
  default Optional<String> previewPermission() {
    return Optional.empty();
  }
}
