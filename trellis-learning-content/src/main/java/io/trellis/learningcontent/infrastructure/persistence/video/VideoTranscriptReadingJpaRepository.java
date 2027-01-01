package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_transcript_reading} (ADR 0004). */
public interface VideoTranscriptReadingJpaRepository
    extends JpaRepository<VideoTranscriptReadingEntity, Long> {

  @Query(
      value =
          """
          SELECT r.* FROM video_transcript_reading r
           WHERE r.transcript_id = :transcriptId
          """,
      nativeQuery = true)
  Optional<VideoTranscriptReadingEntity> findByTranscript(@Param("transcriptId") Long transcriptId);

  @Query(
      value =
          """
          SELECT CAST(r.lines AS text) FROM video_transcript_reading r
           WHERE r.id = :id
          """,
      nativeQuery = true)
  Optional<String> findLines(@Param("id") Long id);

  /** Inserts unless the transcript already has a row; returns the id only when it inserted. */
  @Query(
      value =
          """
          INSERT INTO video_transcript_reading
                 (transcript_id, status, requested_engine_version, requested_at, version)
          VALUES (:transcriptId, :status, :requestedEngineVersion, :requestedAt, :version)
          ON CONFLICT ON CONSTRAINT uq_video_transcript_reading DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  Optional<Long> insertIfAbsent(
      @Param("transcriptId") Long transcriptId,
      @Param("status") String status,
      @Param("requestedEngineVersion") int requestedEngineVersion,
      @Param("requestedAt") Instant requestedAt,
      @Param("version") long version);

  /** A null {@code lines} keeps the stored ones. */
  @Modifying
  @Query(
      value =
          """
          UPDATE video_transcript_reading
             SET status = :status,
                 failure_code = :failureCode,
                 engine_version = :engineVersion,
                 requested_engine_version = :requestedEngineVersion,
                 lines = COALESCE(CAST(:lines AS jsonb), lines),
                 requested_at = :requestedAt,
                 completed_at = :completedAt,
                 version = :version
           WHERE id = :id
             AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("status") String status,
      @Param("failureCode") String failureCode,
      @Param("engineVersion") Integer engineVersion,
      @Param("requestedEngineVersion") int requestedEngineVersion,
      @Param("lines") String lines,
      @Param("requestedAt") Instant requestedAt,
      @Param("completedAt") Instant completedAt,
      @Param("version") long version,
      @Param("expectedVersion") long expectedVersion);

  /** The pieces of the reading line paired with the segment that has exactly this text. */
  @Query(
      value =
          """
          SELECT CAST(l.line -> 'pieces' AS text)
            FROM video_transcript t
            JOIN video_transcript_reading r ON r.transcript_id = t.id
           CROSS JOIN LATERAL jsonb_array_elements(t.segments) WITH ORDINALITY AS s(segment, n)
            JOIN LATERAL jsonb_array_elements(r.lines) WITH ORDINALITY AS l(line, n) ON l.n = s.n
           WHERE t.id = :transcriptId AND s.segment ->> 'text' = :line
           ORDER BY s.n
           LIMIT 1
          """,
      nativeQuery = true)
  Optional<String> findPieces(@Param("transcriptId") long transcriptId, @Param("line") String line);
}
