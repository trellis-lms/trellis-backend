package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_translation_platform_usage} (ADR 0004). */
public interface TranslationPlatformUsageJpaRepository
    extends JpaRepository<TranslationPlatformUsageEntity, Long> {
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_translation_platform_usage (usage_day, requests)
          VALUES (:day, 0)
          ON CONFLICT ON CONSTRAINT uq_video_translation_platform_usage DO NOTHING
          """,
      nativeQuery = true)
  void openDay(@Param("day") LocalDate day);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_translation_platform_usage u
             SET requests = u.requests + 1
            FROM translation_provider_policy p
           WHERE p.id = 1
             AND u.usage_day = :day
             AND u.requests < p.daily_requests_total
          """,
      nativeQuery = true)
  int charge(@Param("day") LocalDate day);

  @Query(
      value = "SELECT u.* FROM video_translation_platform_usage u WHERE u.usage_day = :day",
      nativeQuery = true)
  Optional<TranslationPlatformUsageEntity> findDay(@Param("day") LocalDate day);
}
