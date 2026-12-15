package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.common.context.ActorType;
import io.trellis.identity.domain.user.UserAdminActionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code user_admin_action}, append-only. {@code userId} and {@code sessionId} are plain
 * columns: the user and the (possibly purged) session are separate aggregates (ADR 0004).
 */
@Entity
@Table(name = "user_admin_action")
@Getter
@Setter
@NoArgsConstructor
public class UserAdminActionEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_admin_action_ids")
  @SequenceGenerator(
      name = "user_admin_action_ids",
      sequenceName = "user_admin_action_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "action", nullable = false, length = 24)
  private UserAdminActionType action;

  @Column(name = "session_id")
  private Long sessionId;

  @Column(name = "reason", nullable = false, length = 500)
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", nullable = false, length = 16)
  private ActorType actorType;

  @Column(name = "actor_id", nullable = false, length = 200)
  private String actorId;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;
}
