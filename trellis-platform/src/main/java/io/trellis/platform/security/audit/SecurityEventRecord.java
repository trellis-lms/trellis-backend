package io.trellis.platform.security.audit;

import java.time.Instant;

/** Read model of one persisted security event: who tried what, and how it ended. */
public record SecurityEventRecord(
    long id,
    Instant occurredAt,
    String actorType,
    String actorId,
    String action,
    String outcome,
    String errorCode,
    String correlationId) {}
