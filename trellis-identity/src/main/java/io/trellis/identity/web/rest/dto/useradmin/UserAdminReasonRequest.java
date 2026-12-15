package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.api.dto.UserAdminLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The reason an administrator gives for an account action; it is kept with the action. */
public record UserAdminReasonRequest(
    @NotBlank @Size(max = UserAdminLimits.REASON_MAX_LENGTH) String reason) {}
