package io.trellis.identity.infrastructure.persistence.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

/**
 * Row of {@code user_credential}. A separate aggregate from the user on purpose: reading a user
 * must never drag the credential along with it.
 */
@Entity
@Table(name = "user_credential")
@Getter
@Setter
@NoArgsConstructor
public class UserCredentialEntity implements Persistable<Long> {
  @Transient private boolean newEntity = true;

  @Id
  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @Column(name = "password_changed_at", nullable = false)
  private Instant passwordChangedAt;

  @Column(name = "must_change", nullable = false)
  private boolean mustChange;

  @Override
  public Long getId() {
    return userId;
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
