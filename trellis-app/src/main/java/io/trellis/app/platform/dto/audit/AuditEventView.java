package io.trellis.app.platform.dto.audit;

import io.trellis.platform.audit.AuditEventRecord;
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
    String traceId) {
  public static AuditEventView of(AuditEventRecord event) {
    return new AuditEventView(
        event.id(),
        Long.toString(event.id()),
        event.occurredAt(),
        event.actorType(),
        event.actorId(),
        event.action(),
        event.aggregateType(),
        event.aggregateId(),
        event.correlationId(),
        event.traceId());
  }
}
