package io.trellis.platform.security.audit.persistence;

import io.trellis.platform.security.audit.SecurityEventRecord;

final class SecurityEventEntityMapper {
  private SecurityEventEntityMapper() {}

  static SecurityEventRecord toSecurityEventRecord(final SecurityEventEntity entity) {
    return new SecurityEventRecord(
        entity.id(),
        entity.occurredAt(),
        entity.actorType(),
        entity.actorId(),
        entity.action(),
        entity.outcome(),
        entity.errorCode(),
        entity.correlationId());
  }
}
