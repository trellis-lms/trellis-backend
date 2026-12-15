package io.trellis.identity.infrastructure.persistence.session;

import io.trellis.identity.domain.session.SessionEndReason;
import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityResult;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.net.InetAddress;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

/**
 * Row of {@code user_session_history}: one per native session, written when it opens, closed once
 * when it ends, never deleted. The replacement chain and the client provenance of every session
 * survive here after the live row is purged (ADR 0009). Shares the session's ID, so new-state
 * tracking is explicit, as for {@code user_credential}.
 */
@Entity
@Table(name = "user_session_history")
@Getter
@Setter
@NoArgsConstructor
@SqlResultSetMapping(
    name = UserSessionHistoryEntity.WITH_ACTIVITY,
    entities = @EntityResult(entityClass = UserSessionHistoryEntity.class),
    columns = @ColumnResult(name = "active", type = Boolean.class))
public class UserSessionHistoryEntity implements Persistable<Long> {
  /** A history row plus whether its live row still exists and can refresh. */
  public static final String WITH_ACTIVITY = "UserSessionHistoryWithActivity";

  @Transient private boolean newEntity = true;

  @Id
  @Column(name = "session_id", nullable = false)
  private Long sessionId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "ended_at")
  private Instant endedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "end_reason", length = 24)
  private SessionEndReason endReason;

  @Column(name = "replaced_by_session_id")
  private Long replacedBySessionId;

  @JdbcTypeCode(SqlTypes.INET)
  @Column(name = "client_ip")
  private InetAddress clientIp;

  @Column(name = "user_agent", length = 512)
  private String userAgent;

  @Override
  public Long getId() {
    return sessionId;
  }

  @Override
  public boolean isNew() {
    return newEntity;
  }

  @PostLoad
  @PostPersist
  private void markPersisted() {
    newEntity = false;
  }
}
