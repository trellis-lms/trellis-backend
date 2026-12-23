package io.trellis.classroom.application.teachingclass.view;

import io.trellis.classroom.api.dto.InviteStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * An invite code as its teacher sees it.
 *
 * @param code shown as {@code K7Q-4MP}
 * @param acceptedByName who used it, or null
 */
public record ClassInviteView(
    @NotNull String id,
    @NotNull String code,
    @NotNull InviteStatus status,
    @NotNull Instant expiresAt,
    @NotNull Instant createdAt,
    Instant acceptedAt,
    String acceptedByName,
    Instant revokedAt) {}
