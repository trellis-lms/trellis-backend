package io.trellis.identity.infrastructure.persistence.session;

import io.trellis.identity.application.port.UserSessionRepository;
import io.trellis.identity.domain.session.ActiveAccessSession;
import io.trellis.identity.domain.session.EndedAccessSession;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import io.trellis.identity.domain.user.User;
import io.trellis.identity.infrastructure.persistence.user.UserEntities;
import io.trellis.identity.infrastructure.persistence.user.UserEntity;
import io.trellis.identity.infrastructure.persistence.user.UserJpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * Implements the session port over Spring Data JPA: one repository call plus a mapping per method.
 * Users are read through {@link UserJpaRepository} and mapped by {@link UserEntities}, so a session
 * never carries its own copy of the user mapping.
 */
@Repository
@RequiredArgsConstructor
public class JpaUserSessionRepository implements UserSessionRepository {
  private final UserSessionJpaRepository sessions;
  private final UserSessionHistoryJpaRepository history;
  private final UserJpaRepository users;

  @Override
  public Long createSession(final NewUserSession session) {
    final UserSessionEntity saved =
        sessions.saveAndFlush(UserSessionEntities.toLiveEntity(session));
    history.saveAndFlush(UserSessionEntities.toHistoryEntity(saved.getId(), session));
    return saved.getId();
  }

  @Override
  public List<Long> replaceOtherActiveSessions(
      final Long userId, final Long newSessionId, final Instant endedAt) {
    return List.copyOf(
        sessions.replaceActiveForUser(
            userId, newSessionId, endedAt, SessionEndReason.REPLACED.name()));
  }

  @Override
  public Optional<ActiveAccessSession> findActiveAccessSession(
      final String accessTokenHash, final Instant now) {
    return sessions.findActiveWithUserByAccessToken(accessTokenHash, now).stream()
        .findFirst()
        .map(
            row ->
                new ActiveAccessSession(
                    UserEntities.toDomain((UserEntity) row[0]), (Long) row[1], (Instant) row[2]));
  }

  @Override
  public Optional<EndedAccessSession> findEndedAccessSession(
      final String accessTokenHash, final Instant now) {
    return sessions
        .findEndedByAccessToken(accessTokenHash, now)
        .flatMap(
            session ->
                userOf(session).map(user -> new EndedAccessSession(user, session.getEndReason())));
  }

  @Override
  public Optional<UserSession> lockUnexpiredRefreshSession(
      final String refreshTokenHash, final Instant now) {
    return sessions
        .lockUnexpiredByRefreshToken(refreshTokenHash, now)
        .flatMap(
            session -> userOf(session).map(user -> UserSessionEntities.toDomain(session, user)));
  }

  @Override
  public void rotateSession(
      final Long id,
      final String accessTokenHash,
      final String refreshTokenHash,
      final String previousRefreshTokenHash,
      final Instant accessExpiresAt,
      final Instant refreshExpiresAt,
      final Instant rotatedAt) {
    sessions.rotate(
        id,
        accessTokenHash,
        refreshTokenHash,
        previousRefreshTokenHash,
        accessExpiresAt,
        refreshExpiresAt,
        rotatedAt);
  }

  @Override
  public void endSessionForReplay(final Long id, final Instant endedAt) {
    sessions.endById(id, endedAt, SessionEndReason.REPLAY.name());
  }

  @Override
  public void endSessionByRefreshToken(final String refreshTokenHash, final Instant endedAt) {
    sessions.endByRefreshToken(refreshTokenHash, endedAt, SessionEndReason.LOGOUT.name());
  }

  @Override
  public void endSessionsForPasswordReset(final Long userId, final Instant endedAt) {
    sessions.endAllForUser(userId, endedAt, SessionEndReason.PASSWORD_RESET.name());
  }

  @Override
  public int endSessionsOfUser(
      final Long userId, final SessionEndReason reason, final Instant endedAt) {
    return sessions.endLiveForUser(userId, endedAt, reason.name());
  }

  @Override
  public boolean endSessionOfUser(
      final Long userId,
      final Long sessionId,
      final SessionEndReason reason,
      final Instant endedAt) {
    return sessions.endByIdForUser(sessionId, userId, endedAt, reason.name()) > 0;
  }

  @Override
  public int purgeExpiredSessions(final Instant cutoff, final int limit) {
    return sessions.purgeExpired(cutoff, limit, SessionEndReason.EXPIRED.name());
  }

  private Optional<User> userOf(final UserSessionEntity session) {
    return users.findById(session.getUserId()).map(UserEntities::toDomain);
  }
}
