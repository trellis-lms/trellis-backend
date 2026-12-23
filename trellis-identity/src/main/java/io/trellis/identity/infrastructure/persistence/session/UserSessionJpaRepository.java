package io.trellis.identity.infrastructure.persistence.session;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Native SQL over {@code user_session} (ADR 0004). Every statement that ends a session closes its
 * {@code user_session_history} row in the same statement, through a data-modifying CTE, so the live
 * row and the permanent history cannot disagree; the live row is always written first.
 *
 * <p>Enum columns are bound as text ({@code SessionEndReason.X.name()}): a native statement goes to
 * the driver without Hibernate's enum conversion.
 */
public interface UserSessionJpaRepository extends JpaRepository<UserSessionEntity, Long> {

  /**
   * Hot path of bearer authentication: the live session behind an unexpired access token and its
   * owner in one statement, because it runs on every request that carries a native token. Column 0
   * of each row is the {@code UserEntity}, column 1 the session id (aliased so it does not collide
   * with {@code users.id}); see {@link UserSessionEntity#WITH_USER}. A rejected token costs a
   * second lookup ({@link #findEndedByAccessToken}).
   */
  @NativeQuery(
      value =
          """
        SELECT u.*, s.id AS session_id, s.access_expires_at
          FROM user_session s
          JOIN users u ON u.id = s.user_id
         WHERE s.access_token_hash = :tokenHash
           AND s.revoked_at IS NULL
           AND s.access_expires_at > :now
        """,
      sqlResultSetMapping = UserSessionEntity.WITH_USER)
  List<Object[]> findActiveWithUserByAccessToken(
      @Param("tokenHash") String tokenHash, @Param("now") Instant now);

  /** Cold path of bearer authentication: an unexpired access token of an ended session. */
  @Query(
      value =
          """
        SELECT s.*
          FROM user_session s
         WHERE s.access_token_hash = :tokenHash
           AND s.access_expires_at > :now
           AND s.revoked_at IS NOT NULL
        """,
      nativeQuery = true)
  Optional<UserSessionEntity> findEndedByAccessToken(
      @Param("tokenHash") String tokenHash, @Param("now") Instant now);

  /**
   * Ends every other active session of the user as replaced by {@code newSessionId} and returns
   * their IDs. Runs while the caller holds the {@code users} row lock, so concurrent sign-ins of
   * one account never interleave here. Not {@code @Modifying}: the statement returns rows, and
   * Hibernate flushes pending inserts before any native query.
   */
  @Query(
      value =
          """
        WITH replaced AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE user_id = :userId
               AND id <> :newSessionId
               AND revoked_at IS NULL
         RETURNING id
        ), closed AS (
            UPDATE user_session_history h
               SET ended_at = :endedAt,
                   end_reason = :endReason,
                   replaced_by_session_id = :newSessionId
              FROM replaced r
             WHERE h.session_id = r.id
               AND h.ended_at IS NULL
        )
        SELECT id FROM replaced ORDER BY id
        """,
      nativeQuery = true)
  List<Long> replaceActiveForUser(
      @Param("userId") Long userId,
      @Param("newSessionId") Long newSessionId,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  /**
   * Takes the row lock that makes refresh-token rotation and replay detection atomic. Matching both
   * {@code refresh_token_hash} and {@code previous_refresh_token_hash} lets PostgreSQL's {@code
   * READ COMMITTED} re-evaluation hand the newly rotated row straight to a waiting sibling tab.
   *
   * <p>Only {@code user_session} is in the FROM clause, so the {@code users} row is never locked
   * during refresh.
   */
  @Query(
      value =
          """
        SELECT s.*
          FROM user_session s
         WHERE (s.refresh_token_hash = :tokenHash OR s.previous_refresh_token_hash = :tokenHash)
           AND s.refresh_expires_at > :now
         ORDER BY CASE WHEN s.refresh_token_hash = :tokenHash THEN 0 ELSE 1 END
         LIMIT 1
           FOR UPDATE
        """,
      nativeQuery = true)
  Optional<UserSessionEntity> lockUnexpiredByRefreshToken(
      @Param("tokenHash") String tokenHash, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        UPDATE user_session
           SET access_token_hash = :accessHash,
               refresh_token_hash = :refreshHash,
               previous_refresh_token_hash = :previousRefreshHash,
               access_expires_at = :accessExpiresAt,
               refresh_expires_at = :refreshExpiresAt,
               rotated_at = :rotatedAt
         WHERE id = :id
           AND revoked_at IS NULL
        """,
      nativeQuery = true)
  int rotate(
      @Param("id") Long id,
      @Param("accessHash") String accessHash,
      @Param("refreshHash") String refreshHash,
      @Param("previousRefreshHash") String previousRefreshHash,
      @Param("accessExpiresAt") Instant accessExpiresAt,
      @Param("refreshExpiresAt") Instant refreshExpiresAt,
      @Param("rotatedAt") Instant rotatedAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        WITH ended AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE id = :id
               AND revoked_at IS NULL
         RETURNING id
        )
        UPDATE user_session_history h
           SET ended_at = :endedAt,
               end_reason = :endReason
          FROM ended e
         WHERE h.session_id = e.id
           AND h.ended_at IS NULL
        """,
      nativeQuery = true)
  int endById(
      @Param("id") Long id,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  /**
   * An administrator ends one session; the owner predicate makes another user's id a no-op. The
   * result counts the live rows ended, not the history rows closed. Not {@code @Modifying}: the
   * statement returns a row, like {@link #replaceActiveForUser}.
   */
  @Query(
      value =
          """
        WITH ended AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE id = :id
               AND user_id = :userId
               AND revoked_at IS NULL
         RETURNING id
        ), closed AS (
            UPDATE user_session_history h
               SET ended_at = :endedAt,
                   end_reason = :endReason
              FROM ended e
             WHERE h.session_id = e.id
               AND h.ended_at IS NULL
        )
        SELECT count(*) FROM ended
        """,
      nativeQuery = true)
  int endByIdForUser(
      @Param("id") Long id,
      @Param("userId") Long userId,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  /** Ends every live session of the user and counts them; same shape as {@link #endByIdForUser}. */
  @Query(
      value =
          """
        WITH ended AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE user_id = :userId
               AND revoked_at IS NULL
         RETURNING id
        ), closed AS (
            UPDATE user_session_history h
               SET ended_at = :endedAt,
                   end_reason = :endReason
              FROM ended e
             WHERE h.session_id = e.id
               AND h.ended_at IS NULL
        )
        SELECT count(*) FROM ended
        """,
      nativeQuery = true)
  int endLiveForUser(
      @Param("userId") Long userId,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        WITH ended AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE refresh_token_hash = :tokenHash
               AND revoked_at IS NULL
         RETURNING id
        )
        UPDATE user_session_history h
           SET ended_at = :endedAt,
               end_reason = :endReason
          FROM ended e
         WHERE h.session_id = e.id
           AND h.ended_at IS NULL
        """,
      nativeQuery = true)
  int endByRefreshToken(
      @Param("tokenHash") String tokenHash,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        WITH ended AS (
            UPDATE user_session
               SET revoked_at = :endedAt,
                   end_reason = :endReason
             WHERE user_id = :userId
               AND revoked_at IS NULL
         RETURNING id
        )
        UPDATE user_session_history h
           SET ended_at = :endedAt,
               end_reason = :endReason
          FROM ended e
         WHERE h.session_id = e.id
           AND h.ended_at IS NULL
        """,
      nativeQuery = true)
  int endAllForUser(
      @Param("userId") Long userId,
      @Param("endedAt") Instant endedAt,
      @Param("endReason") String endReason);

  /**
   * Deletes one batch of rows no token can reach and closes the history of those that never ended
   * explicitly, at the moment their last token lapsed. {@code SKIP LOCKED} lets several instances
   * purge at once and never waits on a session that a refresh is rotating.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        WITH doomed AS (
            SELECT id, GREATEST(access_expires_at, refresh_expires_at) AS lapsed_at
              FROM user_session
             WHERE refresh_expires_at < :cutoff
               AND access_expires_at < :cutoff
             ORDER BY id
             LIMIT :batchSize
               FOR UPDATE SKIP LOCKED
        ), closed AS (
            UPDATE user_session_history h
               SET ended_at = d.lapsed_at,
                   end_reason = :expiredReason
              FROM doomed d
             WHERE h.session_id = d.id
               AND h.ended_at IS NULL
        )
        DELETE FROM user_session s
         USING doomed d
         WHERE s.id = d.id
        """,
      nativeQuery = true)
  int purgeExpired(
      @Param("cutoff") Instant cutoff,
      @Param("batchSize") int batchSize,
      @Param("expiredReason") String expiredReason);
}
