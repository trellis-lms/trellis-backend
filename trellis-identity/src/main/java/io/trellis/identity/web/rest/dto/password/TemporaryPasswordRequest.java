package io.trellis.identity.web.rest.dto.password;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The temporary password a user was given and the one they choose instead. */
public record TemporaryPasswordRequest(
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(max = 128) String currentPassword,
    @NotBlank @Size(min = 8, max = 128) String newPassword) {
  @Override
  public String toString() {
    return "TemporaryPasswordRequest[currentPassword=***, newPassword=***]";
  }
}
