package io.trellis.identity.infrastructure.persistence.user;

import io.trellis.identity.domain.user.ExternalIdentityKind;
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

/** Row of {@code user_identity}: how one external principal signs in as a {@code users} row. */
@Entity
@Table(name = "user_identity")
@Getter
@Setter
@NoArgsConstructor
public class UserIdentityEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_identity_ids")
  @SequenceGenerator(
      name = "user_identity_ids",
      sequenceName = "user_identity_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false)
  private ExternalIdentityKind kind;

  @Column(name = "issuer", nullable = false)
  private String issuer;

  @Column(name = "external_id", nullable = false)
  private String externalId;

  @Column(name = "email")
  private String email;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
