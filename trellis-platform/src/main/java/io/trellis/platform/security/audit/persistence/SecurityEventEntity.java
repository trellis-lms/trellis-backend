package io.trellis.platform.security.audit.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "security_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SecurityEventEntity {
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

  @Column(name = "outcome")
  private String outcome;

  @Column(name = "error_code")
  private String errorCode;

  @Column(name = "correlation_id")
  private String correlationId;

  public SecurityEventEntity(
      Instant occurredAt,
      String actorType,
      String actorId,
      String action,
      String outcome,
      String errorCode,
      String correlationId) {
    this.occurredAt = occurredAt;
    this.actorType = actorType;
    this.actorId = actorId;
    this.action = action;
    this.outcome = outcome;
    this.errorCode = errorCode;
    this.correlationId = correlationId;
  }
}
