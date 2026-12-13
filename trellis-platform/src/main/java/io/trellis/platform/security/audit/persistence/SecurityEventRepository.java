package io.trellis.platform.security.audit.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SecurityEventRepository {
  @PersistenceContext private EntityManager entities;

  public void append(SecurityEventEntity event) {
    entities.persist(event);
  }
}
