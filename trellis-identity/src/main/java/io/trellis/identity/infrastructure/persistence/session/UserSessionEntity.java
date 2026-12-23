package io.trellis.identity.infrastructure.persistence.session;

import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.infrastructure.persistence.user.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.ColumnResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityResult;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.SqlResultSetMapping;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Row of {@code user_session}: live session state only, read on every native request and purged
 * once no token can reach it. Permanent provenance lives in {@link UserSessionHistoryEntity} (ADR
 * 0009). {@code userId} is a plain column, not a {@code @ManyToOne}: sessions and users are
 * separate aggregates, and the schema carries no foreign key (ADR 0004).
 */
@Entity
@Table(name = "user_session")
@Getter
@Setter
@NoArgsConstructor
@SqlResultSetMapping(
    name = UserSessionEntity.WITH_USER,
    entities = @EntityResult(entityClass = UserEntity.class),
    columns = {
      @ColumnResult(name = "session_id", type = Long.class),
      @ColumnResult(name = "access_expires_at", type = Instant.class)
    })
public class UserSessionEntity {
  public static final String WITH_USER = "UserSessionWithUser";

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_session_ids")
  @SequenceGenerator(
      name = "user_session_ids",
      sequenceName = "user_session_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "access_token_hash", nullable = false, length = 64)
  private String accessTokenHash;

  @Column(name = "refresh_token_hash", nullable = false, length = 64)
  private String refreshTokenHash;

  @Column(name = "access_expires_at", nullable = false)
  private Instant accessExpiresAt;

  @Column(name = "refresh_expires_at", nullable = false)
  private Instant refreshExpiresAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "rotated_at")
  private Instant rotatedAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "end_reason", length = 24)
  private SessionEndReason endReason;

  @Column(name = "previous_refresh_token_hash", length = 64)
  private String previousRefreshTokenHash;
}
