package io.trellis.identity.infrastructure.persistence.session;

import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionClientMetadata;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.user.User;

/** Converts between session domain records and the live and history entities. */
final class UserSessionEntities {

  private UserSessionEntities() {}

  static UserSessionEntity toLiveEntity(final NewUserSession session) {
    final UserSessionEntity entity = new UserSessionEntity();
    entity.setUserId(session.userId());
    entity.setAccessTokenHash(session.accessTokenHash());
    entity.setRefreshTokenHash(session.refreshTokenHash());
    entity.setAccessExpiresAt(session.accessExpiresAt());
    entity.setRefreshExpiresAt(session.refreshExpiresAt());
    entity.setCreatedAt(session.createdAt());
    return entity;
  }

  static UserSessionHistoryEntity toHistoryEntity(
      final Long sessionId, final NewUserSession session) {
    final SessionClientMetadata metadata =
        session.clientMetadata() == null ? SessionClientMetadata.NONE : session.clientMetadata();
    final UserSessionHistoryEntity entity = new UserSessionHistoryEntity();
    entity.setSessionId(sessionId);
    entity.setUserId(session.userId());
    entity.setCreatedAt(session.createdAt());
    entity.setClientIp(metadata.clientIp());
    entity.setUserAgent(metadata.userAgent());
    return entity;
  }

  static UserSession toDomain(final UserSessionEntity session, final User user) {
    return new UserSession(
        session.getId(),
        user,
        session.getRefreshTokenHash(),
        session.getRefreshExpiresAt(),
        session.getRotatedAt(),
        session.getRevokedAt(),
        session.getEndReason());
  }
}
