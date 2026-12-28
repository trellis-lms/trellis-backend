package io.trellis.platform.events.persistence;

import io.trellis.platform.events.error.EventsMessages;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class OutboxEventEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private UUID eventId;
  private String eventType;

  private short eventVersion;

  private String aggregateType;
  private String aggregateId;
  private String partitionKey;

  private short shard;

  private String topic;

  @JdbcTypeCode(SqlTypes.JSON)
  private String payload;

  @JdbcTypeCode(SqlTypes.JSON)
  private String headers;

  @Column(insertable = false)
  private String status;

  @Column(insertable = false)
  private int attempts;

  private Instant nextAttemptAt;
  private String lastError;
  private Instant createdAt;
  private Instant publishedAt;

  public OutboxEventEntity(
      UUID eventId,
      String eventType,
      int eventVersion,
      String aggregateType,
      String aggregateId,
      String partitionKey,
      int shard,
      String topic,
      String payload,
      String headers,
      Instant now) {
    this.eventId = eventId;
    this.eventType = eventType;
    this.eventVersion = smallint(eventVersion);
    this.aggregateType = aggregateType;
    this.aggregateId = aggregateId;
    this.partitionKey = partitionKey;
    this.shard = smallint(shard);
    this.topic = topic;
    this.payload = payload;
    this.headers = headers;
    createdAt = now;
    nextAttemptAt = now;
  }

  private static short smallint(int value) {
    if (value < Short.MIN_VALUE || value > Short.MAX_VALUE)
      throw new IllegalArgumentException(EventsMessages.SMALLINT_OUT_OF_RANGE);
    return (short) value;
  }
}
