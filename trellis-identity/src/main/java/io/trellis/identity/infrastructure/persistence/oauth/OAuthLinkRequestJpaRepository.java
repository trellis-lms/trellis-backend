package io.trellis.identity.infrastructure.persistence.oauth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code oauth_link_request} (ADR 0004). */
public interface OAuthLinkRequestJpaRepository extends JpaRepository<OAuthLinkRequestEntity, Long> {

  @Query(
      value =
          """
          SELECT r.*
            FROM oauth_link_request r
           WHERE r.token_hash = :tokenHash
             AND r.consumed_at IS NULL
             AND r.expires_at > :now
             AND r.attempts < :maxAttempts
          """,
      nativeQuery = true)
  Optional<OAuthLinkRequestEntity> findLive(
      @Param("tokenHash") String tokenHash,
      @Param("maxAttempts") int maxAttempts,
      @Param("now") Instant now);

  /** Locked so concurrent guesses are counted one by one. */
  @Query(
      value =
          """
          SELECT r.*
            FROM oauth_link_request r
           WHERE r.token_hash = :tokenHash
             AND r.consumed_at IS NULL
             AND r.expires_at > :now
             AND r.attempts < :maxAttempts
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<OAuthLinkRequestEntity> lockLive(
      @Param("tokenHash") String tokenHash,
      @Param("maxAttempts") int maxAttempts,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE oauth_link_request SET attempts = attempts + 1 WHERE id = :id",
      nativeQuery = true)
  int countAttempt(@Param("id") Long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE oauth_link_request
             SET consumed_at = :now
           WHERE id = :id
             AND consumed_at IS NULL
             AND expires_at > :now
          """,
      nativeQuery = true)
  int consume(@Param("id") Long id, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE oauth_link_request
             SET consumed_at = :now
           WHERE user_id = :userId
             AND consumed_at IS NULL
          """,
      nativeQuery = true)
  int consumeOutstanding(@Param("userId") Long userId, @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM oauth_link_request
           WHERE id IN (
                 SELECT id
                   FROM oauth_link_request
                  WHERE expires_at < :cutoff
                  ORDER BY expires_at, id
                  LIMIT :limit
                    FOR UPDATE SKIP LOCKED)
          """,
      nativeQuery = true)
  int purgeExpired(@Param("cutoff") Instant cutoff, @Param("limit") int limit);
}
