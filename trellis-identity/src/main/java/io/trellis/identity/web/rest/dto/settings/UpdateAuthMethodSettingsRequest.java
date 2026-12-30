package io.trellis.identity.web.rest.dto.settings;

import io.trellis.identity.application.usecase.settings.UpdateAuthMethodSettingsCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/admin/settings/auth-methods}; business rules run in the use case. An
 * absent {@code selfTeaching} keeps the stored value.
 */
public record UpdateAuthMethodSettingsRequest(
    @NotNull Boolean password,
    @NotNull Boolean google,
    Boolean selfTeaching,
    @NotNull Long expectedRevision,
    @NotBlank @Size(max = 500) String reason) {

  public UpdateAuthMethodSettingsCommand toCommand() {
    return new UpdateAuthMethodSettingsCommand(
        password, google, selfTeaching, expectedRevision, reason);
  }
}
