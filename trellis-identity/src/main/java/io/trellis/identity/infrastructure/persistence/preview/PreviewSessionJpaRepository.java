package io.trellis.identity.infrastructure.persistence.preview;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Native SQL over {@code preview_session} (ADR 0004). Enum columns are bound as text, because a
 * native statement goes to the driver without Hibernate's enum conversion.
 */
public interface PreviewSessionJpaRepository extends JpaRepository<PreviewSessionEntity, Long> {

  @Query(
      value =
          """
        SELECT p.*
          FROM preview_session p
         WHERE p.user_id = :userId
           AND p.audience = :audience
           AND p.resource_type = :resourceType
           AND p.resource_id = :resourceId
           AND p.content_version = :contentVersion
           AND p.ended_at IS NULL
           AND p.expires_at > :now
         ORDER BY p.id
         LIMIT 1
        """,
      nativeQuery = true)
  Optional<PreviewSessionEntity> findActive(
      @Param("userId") Long userId,
      @Param("audience") String audience,
      @Param("resourceType") String resourceType,
      @Param("resourceId") String resourceId,
      @Param("contentVersion") String contentVersion,
      @Param("now") Instant now);

  @Query(
      value =
          """
        SELECT count(*)
          FROM preview_session p
         WHERE p.user_id = :userId
           AND p.ended_at IS NULL
           AND p.expires_at > :now
        """,
      nativeQuery = true)
  int countActive(@Param("userId") Long userId, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        UPDATE preview_session
           SET ended_at = :endedAt
         WHERE user_id = :userId
           AND ended_at IS NULL
        """,
      nativeQuery = true)
  int endActiveForUser(@Param("userId") Long userId, @Param("endedAt") Instant endedAt);

  // Reads user_session only to find the owner: logout holds the refresh token, not the user id.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        UPDATE preview_session
           SET ended_at = :endedAt
         WHERE ended_at IS NULL
           AND user_id IN (SELECT s.user_id
                             FROM user_session s
                            WHERE s.refresh_token_hash = :tokenHash)
        """,
      nativeQuery = true)
  int endActiveForRefreshTokenOwner(
      @Param("tokenHash") String tokenHash, @Param("endedAt") Instant endedAt);

  /** {@code SKIP LOCKED} lets several instances purge at once without waiting on each other. */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        DELETE FROM preview_session
         WHERE id IN (SELECT id
                        FROM preview_session
                       WHERE COALESCE(ended_at, expires_at) < :cutoff
                       ORDER BY id
                       LIMIT :batchSize
                         FOR UPDATE SKIP LOCKED)
        """,
      nativeQuery = true)
  int purgeFinished(@Param("cutoff") Instant cutoff, @Param("batchSize") int batchSize);
}
