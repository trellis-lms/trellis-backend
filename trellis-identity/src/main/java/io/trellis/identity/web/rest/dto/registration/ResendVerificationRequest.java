package io.trellis.identity.web.rest.dto.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Asks for a new verification link. Wire responses never reveal whether this email exists. */
public record ResendVerificationRequest(@NotBlank @Email @Size(max = 320) String email) {}
