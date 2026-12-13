package io.trellis.platform.security.audit.persistence;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SecurityEventRepository {
  private final EntityManager entities;

  public void append(SecurityEventEntity event) {
    entities.persist(event);
  }
}
