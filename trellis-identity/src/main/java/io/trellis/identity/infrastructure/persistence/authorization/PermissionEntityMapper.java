package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.identity.application.view.PermissionView;

final class PermissionEntityMapper {
  private PermissionEntityMapper() {}

  static PermissionView toPermissionView(final PermissionRepository.PermissionRoleCount row) {
    return new PermissionView(row.getCode(), row.getModule(), row.getRoleCount());
  }
}
