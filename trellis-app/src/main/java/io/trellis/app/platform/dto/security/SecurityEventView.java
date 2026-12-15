package io.trellis.app.platform.dto.security;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Operator view of one security event. */
public record SecurityEventView(
    @NotNull String id,
    @NotNull Instant occurredAt,
    @NotNull String actorType,
    @NotNull String actorId,
    @NotNull String action,
    @NotNull String outcome,
    String errorCode,
    @NotNull String correlationId) {}
