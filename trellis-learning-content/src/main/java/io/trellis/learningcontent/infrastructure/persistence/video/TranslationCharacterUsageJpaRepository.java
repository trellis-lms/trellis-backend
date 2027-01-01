package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_character_usage} (ADR 0004). */
public interface TranslationCharacterUsageJpaRepository
    extends JpaRepository<TranslationCharacterUsageEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO translation_provider_character_usage (provider, usage_month, used, reserved)
          VALUES (:provider, :month, 0, 0)
          ON CONFLICT (provider, usage_month) DO NOTHING
          """,
      nativeQuery = true)
  int openMonth(@Param("provider") String provider, @Param("month") LocalDate month);

  // One conditional update with the limit joined in: a concurrent booking waits for the row and is
  // checked against what the first one left.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_character_usage u
             SET reserved = u.reserved + :characters
            FROM translation_provider_setting s
           WHERE u.provider = :provider
             AND u.usage_month = :month
             AND s.provider = u.provider
             AND u.used + u.reserved + :characters <= s.monthly_char_limit
          """,
      nativeQuery = true)
  int reserve(
      @Param("provider") String provider,
      @Param("month") LocalDate month,
      @Param("characters") long characters);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_character_usage u
             SET refused_limit = s.monthly_char_limit
            FROM translation_provider_setting s
           WHERE u.provider = :provider
             AND u.usage_month = :month
             AND s.provider = u.provider
          """,
      nativeQuery = true)
  int markRefused(@Param("provider") String provider, @Param("month") LocalDate month);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_character_usage
             SET reserved = reserved - :reserved,
                 used = used + :used
           WHERE provider = :provider
             AND usage_month = :month
          """,
      nativeQuery = true)
  int move(
      @Param("provider") String provider,
      @Param("month") LocalDate month,
      @Param("reserved") long reserved,
      @Param("used") long used);

  @Query(
      value = "SELECT u.* FROM translation_provider_character_usage u WHERE u.usage_month = :month",
      nativeQuery = true)
  List<TranslationCharacterUsageEntity> findMonth(@Param("month") LocalDate month);
}
