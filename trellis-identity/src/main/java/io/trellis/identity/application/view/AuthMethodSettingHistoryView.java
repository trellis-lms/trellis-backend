package io.trellis.identity.application.view;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Historical revision entry for sign-in method settings.
 *
 * @param changedByName the display name of the account in {@code changedBy}, null when no account
 *     made the change
 */
public record AuthMethodSettingHistoryView(
    @NotNull long revision,
    @NotNull boolean password,
    @NotNull boolean google,
    @NotNull boolean selfTeaching,
    @NotNull String reason,
    @NotNull String changedBy,
    String changedByName,
    @NotNull Instant changedAt) {}
