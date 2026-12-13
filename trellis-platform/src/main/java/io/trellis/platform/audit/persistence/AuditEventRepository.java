package io.trellis.platform.audit.persistence;

import org.springframework.data.repository.Repository;

public interface AuditEventRepository extends Repository<AuditEventEntity, Long> {
  AuditEventEntity save(AuditEventEntity event);
}
