package io.trellis.app.platform.infrastructure.persistence.maintenance;

import io.trellis.app.error.AppMessages;
import io.trellis.app.platform.application.port.MaintenanceSettings;
import io.trellis.app.platform.application.view.MaintenanceStatus;
import io.trellis.app.platform.domain.maintenance.MaintenanceSetting;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** JPA adapter for {@link MaintenanceSettings}. */
@Repository
@RequiredArgsConstructor
class JpaMaintenanceSettings implements MaintenanceSettings {
  private final PlatformMaintenanceJpaRepository rows;

  @Override
  public MaintenanceStatus current() {
    return rows.findSingleton()
        .map(PlatformMaintenanceEntityMapper::toMaintenanceStatus)
        .orElseThrow(() -> new IllegalStateException(AppMessages.MAINTENANCE_SETTING_MISSING));
  }

  @Override
  public boolean update(
      final MaintenanceSetting setting,
      final long expectedVersion,
      final Instant updatedAt,
      final Long updatedBy) {
    return rows.updateIfVersionMatches(
            setting.enabled(),
            setting.title(),
            setting.message(),
            updatedAt,
            updatedBy,
            expectedVersion)
        == 1;
  }
}
