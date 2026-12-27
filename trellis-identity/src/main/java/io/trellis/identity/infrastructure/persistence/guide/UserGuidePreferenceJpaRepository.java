package io.trellis.identity.infrastructure.persistence.guide;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code user_guide_preference} (ADR 0004). */
public interface UserGuidePreferenceJpaRepository
    extends JpaRepository<UserGuidePreferenceEntity, Long> {

  @Query(
      value =
          """
        SELECT p.*
          FROM user_guide_preference p
         WHERE p.user_id = :userId
         ORDER BY p.role, p.guide_key
        """,
      nativeQuery = true)
  List<UserGuidePreferenceEntity> findByOwner(@Param("userId") Long userId);

  // The cap is a soft one: it only has to stop a client from filling the table with made-up keys.
  // An existing entry is always writable.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        INSERT INTO user_guide_preference (user_id, role, guide_key, enabled, updated_at)
        SELECT :userId, :role, :key, :enabled, :now
         WHERE (SELECT count(*) FROM user_guide_preference WHERE user_id = :userId) < :maxPerUser
            OR EXISTS (SELECT 1
                         FROM user_guide_preference
                        WHERE user_id = :userId
                          AND role = :role
                          AND guide_key = :key)
        ON CONFLICT (user_id, role, guide_key)
        DO UPDATE SET enabled = EXCLUDED.enabled, updated_at = EXCLUDED.updated_at
        """,
      nativeQuery = true)
  int upsert(
      @Param("userId") Long userId,
      @Param("role") String role,
      @Param("key") String key,
      @Param("enabled") boolean enabled,
      @Param("now") Instant now,
      @Param("maxPerUser") int maxPerUser);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
        INSERT INTO user_guide_preference (user_id, role, guide_key, enabled, updated_at)
        SELECT :userId, :role, :key, :enabled, :now
         WHERE (SELECT count(*) FROM user_guide_preference WHERE user_id = :userId) < :maxPerUser
        ON CONFLICT (user_id, role, guide_key) DO NOTHING
        """,
      nativeQuery = true)
  int insertIfAbsent(
      @Param("userId") Long userId,
      @Param("role") String role,
      @Param("key") String key,
      @Param("enabled") boolean enabled,
      @Param("now") Instant now,
      @Param("maxPerUser") int maxPerUser);
}
