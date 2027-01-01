package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code translation_provider_character_reservation} (ADR 0004). */
public interface TranslationCharacterReservationJpaRepository
    extends JpaRepository<TranslationCharacterReservationEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO translation_provider_character_reservation
              (idempotency_key, provider, usage_month, characters, state, reserved_at)
          VALUES (:key, :provider, :month, :characters, 'RESERVED', :at)
          ON CONFLICT (idempotency_key) DO NOTHING
          """,
      nativeQuery = true)
  int insert(
      @Param("key") String key,
      @Param("provider") String provider,
      @Param("month") LocalDate month,
      @Param("characters") long characters,
      @Param("at") Instant at);

  @Query(
      value =
          "SELECT r.* FROM translation_provider_character_reservation r"
              + " WHERE r.idempotency_key = :key",
      nativeQuery = true)
  Optional<TranslationCharacterReservationEntity> findByKey(@Param("key") String key);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "DELETE FROM translation_provider_character_reservation WHERE idempotency_key = :key",
      nativeQuery = true)
  int deleteByKey(@Param("key") String key);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE translation_provider_character_reservation
             SET state = :state
           WHERE idempotency_key = :key
             AND state = 'RESERVED'
          """,
      nativeQuery = true)
  int close(@Param("key") String key, @Param("state") String state);
}
