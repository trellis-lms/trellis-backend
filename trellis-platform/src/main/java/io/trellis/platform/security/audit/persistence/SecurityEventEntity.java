package io.trellis.platform.security.audit.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Getter(AccessLevel.PACKAGE)
@Accessors(fluent = true)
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
      final Instant occurredAt,
      final String actorType,
      final String actorId,
      final String action,
      final String outcome,
      final String errorCode,
      final String correlationId) {
    this.occurredAt = occurredAt;
    this.actorType = actorType;
    this.actorId = actorId;
    this.action = action;
    this.outcome = outcome;
    this.errorCode = errorCode;
    this.correlationId = correlationId;
  }
}
