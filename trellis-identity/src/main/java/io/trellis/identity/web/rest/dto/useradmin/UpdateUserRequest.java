package io.trellis.identity.web.rest.dto.useradmin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** What to change about an account; a field left out stays as it is. */
public record UpdateUserRequest(
    @Pattern(regexp = "(?s).*\\S.*") @Size(max = 200) String displayName,
    @Pattern(regexp = "(?s).*\\S.*") @Email @Size(max = 320) String email) {
  @Override
  public String toString() {
    return "UpdateUserRequest[redacted]";
  }
}
