package io.trellis.app.platform.dto.audit;

import jakarta.validation.constraints.NotNull;

/** Null retention means keep forever; deletion is not enabled by this setting. */
public record AuditSettingsView(String retention, @NotNull boolean purgeEnabled) {}
