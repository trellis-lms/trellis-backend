package io.trellis.app.platform.mapper;

import io.trellis.app.platform.application.view.MaintenanceStatus;
import io.trellis.app.platform.dto.maintenance.MaintenanceView;

public final class MaintenanceMapper {
  private MaintenanceMapper() {}

  public static MaintenanceView toMaintenanceView(final MaintenanceStatus status) {
    return new MaintenanceView(
        status.enabled(), status.title(), status.message(), status.version(), status.updatedAt());
  }
}
