package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;

/** A permission that exists and the number of system roles that include it. */
public record PermissionView(
    @NotNull String code, @NotNull String module, @NotNull long roleCount) {}
