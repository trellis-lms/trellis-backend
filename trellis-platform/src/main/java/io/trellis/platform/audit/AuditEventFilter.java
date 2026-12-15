package io.trellis.platform.audit;

import java.time.Instant;

/** Optional filters for audit-event search; a null or blank text means "any". */
public record AuditEventFilter(
    String aggregateType,
    String aggregateId,
    String actorId,
    String action,
    String correlationId,
    Instant occurredFrom,
    Instant occurredTo) {

  /** The filters that predate {@code action} and {@code correlationId}. */
  public AuditEventFilter(
      final String aggregateType,
      final String aggregateId,
      final String actorId,
      final Instant occurredFrom,
      final Instant occurredTo) {
    this(aggregateType, aggregateId, actorId, null, null, occurredFrom, occurredTo);
  }
}
