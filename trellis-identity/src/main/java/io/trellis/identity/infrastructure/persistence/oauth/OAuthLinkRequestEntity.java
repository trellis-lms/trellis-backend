package io.trellis.identity.infrastructure.persistence.oauth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Row of {@code oauth_link_request}: one verified identity waiting for an account password. */
@Entity
@Table(name = "oauth_link_request")
@Getter
@Setter
@NoArgsConstructor
public class OAuthLinkRequestEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "oauth_link_request_ids")
  @SequenceGenerator(
      name = "oauth_link_request_ids",
      sequenceName = "oauth_link_request_id_seq",
      allocationSize = 1)
  @Column(name = "id", nullable = false)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "issuer", nullable = false)
  private String issuer;

  @Column(name = "external_id", nullable = false)
  private String externalId;

  @Column(name = "email", nullable = false)
  private String email;

  @Column(name = "token_hash", nullable = false, length = 64)
  private String tokenHash;

  @Column(name = "attempts", nullable = false)
  private int attempts;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "consumed_at")
  private Instant consumedAt;
}
