package io.trellis.identity.application.port;

import io.trellis.identity.domain.session.ActiveAccessSession;
import io.trellis.identity.domain.session.EndedAccessSession;
import io.trellis.identity.domain.session.NewUserSession;
import io.trellis.identity.domain.session.SessionEndReason;
import io.trellis.identity.domain.session.UserSession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Persistence boundary for native sessions: the live {@code user_session} rows read on every
 * request, and the permanent {@code user_session_history} written in the same transaction as each
 * session's creation and end (ADR 0009).
 *
 * <p>Lock order: sign-in holds the {@code users} row lock before calling {@link
 * #replaceOtherActiveSessions}; refresh locks only {@code user_session}. Every statement touches
 * {@code user_session} before {@code user_session_history}.
 */
public interface UserSessionRepository {

  /** Opens the session and its history row; returns the new session ID. */
  Long createSession(NewUserSession session);

  /**
   * Ends every other active session of the user as {@code REPLACED} by {@code newSessionId} and
   * returns the ended session IDs in ascending order.
   */
  List<Long> replaceOtherActiveSessions(Long userId, Long newSessionId, Instant endedAt);

  /**
   * The session behind an unexpired access token of an active session, with its user. It runs on
   * every request that carries a native token.
   */
  Optional<ActiveAccessSession> findActiveAccessSession(String accessTokenHash, Instant now);

  /**
   * The session behind an unexpired access token that no longer authenticates because the session
   * ended. Only consulted after {@link #findActiveAccessSession} found nothing.
   */
  Optional<EndedAccessSession> findEndedAccessSession(String accessTokenHash, Instant now);

  /**
   * Locks the unexpired session whose current or immediately previous refresh token has this hash,
   * whether or not it has ended.
   */
  Optional<UserSession> lockUnexpiredRefreshSession(String refreshTokenHash, Instant now);

  void rotateSession(
      Long id,
      String accessTokenHash,
      String refreshTokenHash,
      String previousRefreshTokenHash,
      Instant accessExpiresAt,
      Instant refreshExpiresAt,
      Instant rotatedAt);

  void endSessionForReplay(Long id, Instant endedAt);

  void endSessionByRefreshToken(String refreshTokenHash, Instant endedAt);

  void endSessionsForPasswordReset(Long userId, Instant endedAt);

  /** Ends every live session of the user for one reason; returns how many were live. */
  int endSessionsOfUser(Long userId, SessionEndReason reason, Instant endedAt);

  /**
   * Ends one live session of this user; false when it is not live (already ended or purged) or
   * belongs to someone else.
   */
  boolean endSessionOfUser(Long userId, Long sessionId, SessionEndReason reason, Instant endedAt);

  /**
   * Deletes up to {@code limit} live rows whose access and refresh tokens both lapsed before {@code
   * cutoff}, closing their history rows as {@code EXPIRED}. Rows locked by another instance are
   * skipped. Returns the number deleted.
   */
  int purgeExpiredSessions(Instant cutoff, int limit);
}
