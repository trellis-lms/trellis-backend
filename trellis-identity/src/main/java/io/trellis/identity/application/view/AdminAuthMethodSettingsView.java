package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/** Current sign-in method settings, OIDC provider readiness, and revision history for admins. */
public record AdminAuthMethodSettingsView(
    @NotNull AuthMethodsView authMethods,
    @NotNull boolean googleConfigured,
    @NotNull boolean selfTeaching,
    @NotNull long revision,
    @NotNull Instant updatedAt,
    @NotNull String updatedBy,
    @NotNull List<AuthMethodSettingHistoryView> history) {}
