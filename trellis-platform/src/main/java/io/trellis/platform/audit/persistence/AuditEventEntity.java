package io.trellis.platform.audit.persistence;

import io.trellis.platform.aspect.audit.AuditEntry;
import io.trellis.platform.audit.AuditEventRecord;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "audit_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditEventEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "occurred_at")
  private Instant occurredAt;

  @Column(name = "actor_type")
  private String actorType;

  @Column(name = "actor_id")
  private String actorId;

  @Column(name = "action")
  private String action;

  @Column(name = "aggregate_type")
  private String aggregateType;

  @Column(name = "aggregate_id")
  private String aggregateId;

  @Column(name = "correlation_id")
  private String correlationId;

  @Column(name = "trace_id")
  private String traceId;

  public AuditEventEntity(AuditEntry entry) {
    occurredAt = entry.occurredAt();
    actorType = entry.context().actor().type().name();
    actorId = entry.context().actor().id();
    action = entry.action();
    aggregateType = entry.aggregateType();
    aggregateId = entry.aggregateId();
    correlationId = entry.context().correlationId();
    traceId = entry.context().traceId();
  }

  public AuditEventRecord toRecord() {
    return new AuditEventRecord(
        id,
        occurredAt,
        actorType,
        actorId,
        action,
        aggregateType,
        aggregateId,
        correlationId,
        traceId);
  }
}
