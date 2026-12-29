package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.api.dto.UserAdminLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A temporary password for an account, under the registration rules, and why it is set. */
public record SetUserPasswordRequest(
    @NotBlank @Size(min = 8, max = 128) String newPassword,
    @NotBlank @Size(max = UserAdminLimits.REASON_MAX_LENGTH) String reason) {
  @Override
  public String toString() {
    return "SetUserPasswordRequest[newPassword=***]";
  }
}
