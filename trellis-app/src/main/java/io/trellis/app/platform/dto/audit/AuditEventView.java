package io.trellis.app.platform.dto.audit;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Operator view of one audit event. */
public record AuditEventView(
    @NotNull long id,
    @NotNull String eventId,
    @NotNull Instant occurredAt,
    @NotNull String actorType,
    @NotNull String actorId,
    @NotNull String action,
    @NotNull String aggregateType,
    String aggregateId,
    @NotNull String correlationId,
    String traceId) {}
