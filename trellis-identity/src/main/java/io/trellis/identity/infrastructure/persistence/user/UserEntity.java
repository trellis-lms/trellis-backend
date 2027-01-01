package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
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

/** Row of {@code users}. Credentials live in {@link UserCredentialEntity}, never here. */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@SqlResultSetMapping(
    name = UserEntity.WITH_ADMINISTRATOR_FLAG,
    entities = @EntityResult(entityClass = UserEntity.class),
    columns = @ColumnResult(name = "only_administrator", type = Boolean.class))
@SqlResultSetMapping(
    name = UserEntity.WITH_SECURITY_SUMMARY,
    entities = @EntityResult(entityClass = UserEntity.class),
    columns = {
      @ColumnResult(name = "last_sign_in_at", type = Instant.class),
      @ColumnResult(name = "active_sessions", type = Long.class),
      @ColumnResult(name = "role_names", type = String.class),
      @ColumnResult(name = "external_identity", type = Boolean.class),
      @ColumnResult(name = "only_administrator", type = Boolean.class)
    })
public class UserEntity {
  /** The user plus whether they are the only active administrator, for the directory's rows. */
  public static final String WITH_ADMINISTRATOR_FLAG = "UserWithAdministratorFlag";

  /** The user plus the aggregates of the administrator's detail, from one statement. */
  public static final String WITH_SECURITY_SUMMARY = "UserWithSecuritySummary";

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "users_ids")
  @SequenceGenerator(name = "users_ids", sequenceName = "users_id_seq", allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false)
  private UserType type;

  @Column(name = "email")
  private String email;

  @Column(name = "display_name", nullable = false)
  private String displayName;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private UserStatus status;

  @Column(name = "email_verified_at")
  private Instant emailVerifiedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
