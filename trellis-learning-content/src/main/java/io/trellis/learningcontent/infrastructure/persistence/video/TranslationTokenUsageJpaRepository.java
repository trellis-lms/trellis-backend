package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_token_usage} (ADR 0004). */
public interface TranslationTokenUsageJpaRepository
    extends JpaRepository<TranslationTokenUsageEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO translation_provider_token_usage AS u
              (provider, usage_day, input_tokens, output_tokens)
          VALUES (:provider, :day, :input, :output)
          ON CONFLICT ON CONSTRAINT uq_translation_provider_token_usage DO UPDATE
             SET input_tokens = u.input_tokens + EXCLUDED.input_tokens,
                 output_tokens = u.output_tokens + EXCLUDED.output_tokens
          """,
      nativeQuery = true)
  void add(
      @Param("provider") String provider,
      @Param("day") LocalDate day,
      @Param("input") long input,
      @Param("output") long output);

  @Query(
      value = "SELECT u.* FROM translation_provider_token_usage u WHERE u.usage_day = :day",
      nativeQuery = true)
  List<TranslationTokenUsageEntity> findDay(@Param("day") LocalDate day);
}
