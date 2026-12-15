package io.trellis.app.platform.dto.maintenance;

import io.trellis.app.platform.application.usecase.maintenance.UpdateMaintenanceCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/platform/maintenance}; shape only. The message-while-enabled rule lives
 * in the domain.
 */
public record UpdateMaintenanceRequest(
    @NotNull Boolean enabled,
    @NotNull @Size(max = 120) String title,
    @NotNull @Size(max = 1000) String message,
    @NotNull @Min(1) Long expectedVersion) {

  public UpdateMaintenanceCommand toCommand() {
    return new UpdateMaintenanceCommand(enabled, title, message, expectedVersion);
  }
}
