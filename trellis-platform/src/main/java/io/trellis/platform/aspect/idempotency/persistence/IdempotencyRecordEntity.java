package io.trellis.platform.aspect.idempotency.persistence;

import io.trellis.platform.aspect.idempotency.IdempotencyStore;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "idempotency_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyRecordEntity {
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 16)
  private IdempotencyStatus status;

  @Column(name = "response")
  private String response;

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "updated_at")
  private Instant updatedAt;

  @Column(name = "expires_at")
  private Instant expiresAt;

  @EmbeddedId private IdempotencyRecordKey id;

  public IdempotencyStore.Claim existingClaim() {
    return switch (status) {
      case COMPLETED -> new IdempotencyStore.Claim.Replay(response);
      case IN_PROGRESS -> new IdempotencyStore.Claim.InProgress();
    };
  }
}
