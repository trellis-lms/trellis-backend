package io.trellis.platform.events.outbox;

import io.trellis.platform.events.persistence.OutboxEventEntity;
import java.time.Instant;
import java.util.UUID;

/** A due head-of-key row read by the relay. */
record PendingRow(
    long id,
    UUID eventId,
    String eventType,
    int eventVersion,
    String aggregateType,
    String aggregateId,
    String partitionKey,
    String topic,
    String payload,
    String headers,
    Instant createdAt,
    int attempts) {

  static PendingRow from(OutboxEventEntity row) {
    return new PendingRow(
        row.getId(),
        row.getEventId(),
        row.getEventType(),
        row.getEventVersion(),
        row.getAggregateType(),
        row.getAggregateId(),
        row.getPartitionKey(),
        row.getTopic(),
        row.getPayload(),
        row.getHeaders(),
        row.getCreatedAt(),
        row.getAttempts());
  }
}
