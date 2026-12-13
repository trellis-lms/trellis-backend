package io.trellis.platform.security.audit.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "security_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class SecurityEventEntity {
  @Id
  @Column(name = "id")
  private UUID id;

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
}
