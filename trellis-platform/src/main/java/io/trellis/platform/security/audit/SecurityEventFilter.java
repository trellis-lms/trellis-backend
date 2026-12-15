package io.trellis.platform.security.audit;

import java.time.Instant;

/** Optional filters for security-event search; a null or blank text means "any". */
public record SecurityEventFilter(
    String actorId,
    String action,
    String outcome,
    String errorCode,
    String correlationId,
    Instant occurredFrom,
    Instant occurredTo) {}
