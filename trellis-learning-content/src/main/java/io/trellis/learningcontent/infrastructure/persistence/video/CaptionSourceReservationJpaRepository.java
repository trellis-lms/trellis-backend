package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code caption_source_reservation} (ADR 0004). */
public interface CaptionSourceReservationJpaRepository
    extends JpaRepository<CaptionSourceReservationEntity, Long> {

  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO caption_source_reservation
              (reservation_key, source, usage_day, state, cost_micros, created_at)
          VALUES (:key, :source, :day, 'RESERVED', :cost, :at)
          ON CONFLICT ON CONSTRAINT uq_caption_source_reservation_key DO NOTHING
          """,
      nativeQuery = true)
  int add(
      @Param("key") String key,
      @Param("source") String source,
      @Param("day") LocalDate day,
      @Param("cost") long cost,
      @Param("at") Instant at);

  @Query(
      value =
          """
          SELECT r.* FROM caption_source_reservation r
           WHERE r.reservation_key = :key
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<CaptionSourceReservationEntity> lockByKey(@Param("key") String key);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "DELETE FROM caption_source_reservation WHERE reservation_key = :key",
      nativeQuery = true)
  int deleteByKey(@Param("key") String key);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE caption_source_reservation
             SET state = 'SETTLED',
                 outcome = :outcome,
                 cost_micros = :cost,
                 duration_ms = :durationMs
           WHERE reservation_key = :key
             AND state = 'RESERVED'
          """,
      nativeQuery = true)
  int settle(
      @Param("key") String key,
      @Param("outcome") String outcome,
      @Param("cost") long cost,
      @Param("durationMs") long durationMs);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          DELETE FROM caption_source_reservation
           WHERE id IN (SELECT id FROM caption_source_reservation
                         WHERE created_at < :before
                         ORDER BY created_at
                         LIMIT :limit
                           FOR UPDATE SKIP LOCKED)
          """,
      nativeQuery = true)
  int purge(@Param("before") Instant before, @Param("limit") int limit);
}
