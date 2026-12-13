package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;

/**
 * Enabled user sign-in methods returned by admin settings endpoints. Kept apart from the {@code
 * AuthMethods} of {@code GET /api/app-config} because both names are published OpenAPI schemas that
 * generated clients already use.
 */
public record AuthMethodsView(@NotNull boolean password, @NotNull boolean google) {}
