package io.trellis.identity.infrastructure.persistence.authorization;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** A global grant an administrator revoked; written and read by native SQL only. */
@Entity
@Table(name = "role_grant_removal")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoleGrantRemovalEntity {
  @EmbeddedId private RoleGrantRemovalKey id;

  @Column(name = "removed_at", nullable = false)
  private Instant removedAt;

  @Column(name = "removed_by", nullable = false, length = 200)
  private String removedBy;
}
