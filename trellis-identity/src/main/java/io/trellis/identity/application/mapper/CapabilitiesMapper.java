package io.trellis.identity.application.mapper;

import io.trellis.common.security.Permission;
import io.trellis.common.security.ResourceScope;
import io.trellis.identity.application.view.MyCapabilitiesView;
import io.trellis.platform.security.authz.ResourceRelationship;
import java.util.Set;

/** Builds a deterministic wire projection of a scoped authorization result. */
public final class CapabilitiesMapper {
  private CapabilitiesMapper() {}

  public static MyCapabilitiesView toMyCapabilitiesView(
      final ResourceScope scope,
      final Set<Permission> permissions,
      final ResourceRelationship relationship) {
    return new MyCapabilitiesView(
        scope.format(),
        permissions.stream().map(Permission::value).sorted().toList(),
        relationship);
  }
}
