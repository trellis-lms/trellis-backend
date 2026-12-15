package io.trellis.app.platform.infrastructure.persistence.maintenance;

import io.trellis.app.platform.application.view.MaintenanceStatus;

final class PlatformMaintenanceEntityMapper {
  private PlatformMaintenanceEntityMapper() {}

  static MaintenanceStatus toMaintenanceStatus(final PlatformMaintenanceEntity entity) {
    return new MaintenanceStatus(
        entity.isEnabled(),
        entity.getTitle(),
        entity.getMessage(),
        entity.getVersion(),
        entity.getUpdatedAt());
  }
}
