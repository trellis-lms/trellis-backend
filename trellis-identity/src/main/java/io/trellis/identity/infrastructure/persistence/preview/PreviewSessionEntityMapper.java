package io.trellis.identity.infrastructure.persistence.preview;

import io.trellis.identity.domain.preview.PreviewSession;

/** Maps preview entities to domain state; entities never leave the infrastructure layer. */
final class PreviewSessionEntityMapper {
  private PreviewSessionEntityMapper() {}

  static PreviewSession toDomain(final PreviewSessionEntity row) {
    return new PreviewSession(
        row.getId(),
        row.getUserId(),
        row.getUserSessionId(),
        row.getAudience(),
        row.getResourceType(),
        row.getResourceId(),
        row.getContentVersion(),
        row.getStartedAt(),
        row.getExpiresAt(),
        row.getEndedAt());
  }

  static PreviewSessionEntity toNewEntity(final PreviewSession session) {
    final PreviewSessionEntity row = new PreviewSessionEntity();
    row.setUserId(session.userId());
    row.setUserSessionId(session.userSessionId());
    row.setAudience(session.audience());
    row.setResourceType(session.resourceType());
    row.setResourceId(session.resourceId());
    row.setContentVersion(session.contentVersion());
    row.setStartedAt(session.startedAt());
    row.setExpiresAt(session.expiresAt());
    row.setEndedAt(session.endedAt());
    return row;
  }
}
