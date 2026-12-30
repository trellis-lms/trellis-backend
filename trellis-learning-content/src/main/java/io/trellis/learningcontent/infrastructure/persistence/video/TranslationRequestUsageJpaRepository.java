package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_translation_request_usage} (ADR 0004). */
public interface TranslationRequestUsageJpaRepository
    extends JpaRepository<TranslationRequestUsageEntity, Long> {
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_translation_request_usage (user_id, usage_day, requests)
          VALUES (:userId, :day, 0)
          ON CONFLICT ON CONSTRAINT uq_video_translation_request_usage DO NOTHING
          """,
      nativeQuery = true)
  void openDay(@Param("userId") long userId, @Param("day") LocalDate day);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_translation_request_usage u
             SET requests = u.requests + 1
            FROM translation_provider_policy p
           WHERE p.id = 1
             AND u.user_id = :userId
             AND u.usage_day = :day
             AND u.requests < p.daily_requests_per_user
          """,
      nativeQuery = true)
  int charge(@Param("userId") long userId, @Param("day") LocalDate day);
}
