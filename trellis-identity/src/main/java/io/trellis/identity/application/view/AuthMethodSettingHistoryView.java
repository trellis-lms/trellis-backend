package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Historical revision entry for sign-in method settings. */
public record AuthMethodSettingHistoryView(
    @NotNull long revision,
    @NotNull boolean password,
    @NotNull boolean google,
    @NotNull String reason,
    @NotNull String changedBy,
    @NotNull Instant changedAt) {}
