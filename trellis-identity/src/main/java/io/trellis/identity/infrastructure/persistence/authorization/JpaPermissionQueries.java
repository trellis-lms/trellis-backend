package io.trellis.identity.infrastructure.persistence.authorization;

import io.trellis.identity.application.port.PermissionQueries;
import io.trellis.identity.application.view.PermissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JpaPermissionQueries implements PermissionQueries {
  private final PermissionRepository permissions;

  @Override
  public List<PermissionView> list() {
    return permissions.listWithRoleCounts().stream()
        .map(PermissionEntityMapper::toPermissionView)
        .toList();
  }
}
