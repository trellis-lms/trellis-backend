package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_transcript_translation} (ADR 0004). */
public interface VideoTranscriptTranslationJpaRepository
    extends JpaRepository<VideoTranscriptTranslationEntity, Long> {

  @Query(
      value =
          """
          SELECT t.* FROM video_transcript_translation t
           WHERE t.transcript_id = :transcriptId
             AND t.target_language = :targetLanguage
          """,
      nativeQuery = true)
  Optional<VideoTranscriptTranslationEntity> findByTarget(
      @Param("transcriptId") Long transcriptId, @Param("targetLanguage") String targetLanguage);

  @Query(
      value =
          """
          SELECT t.target_language FROM video_transcript_translation t
           WHERE t.transcript_id = :transcriptId
           ORDER BY t.target_language
          """,
      nativeQuery = true)
  List<String> findTargets(@Param("transcriptId") Long transcriptId);

  @Query(
      value =
          """
          SELECT CAST(t.segments AS text) FROM video_transcript_translation t WHERE t.id = :id
          """,
      nativeQuery = true)
  Optional<String> findSegments(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT CAST(t.words AS text) FROM video_transcript_translation t WHERE t.id = :id
          """,
      nativeQuery = true)
  Optional<String> findWords(@Param("id") Long id);

  /** Inserts unless the (transcript, language) key exists; returns the id only when it inserted. */
  @Query(
      value =
          """
          INSERT INTO video_transcript_translation
                 (transcript_id, target_language, engine, segments, words, created_at,
                  contributed_by_learner_id)
          VALUES (:transcriptId, :targetLanguage, :engine, CAST(:segments AS jsonb),
                  CAST(:words AS jsonb), :createdAt, :contributedBy)
          ON CONFLICT ON CONSTRAINT uq_video_transcript_translation DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  Optional<Long> insertIfAbsent(
      @Param("transcriptId") Long transcriptId,
      @Param("targetLanguage") String targetLanguage,
      @Param("engine") String engine,
      @Param("segments") String segments,
      @Param("words") String words,
      @Param("createdAt") Instant createdAt,
      @Param("contributedBy") Long contributedByLearnerId);

  /**
   * Inserts, or overwrites the row of the key while its engine is still the replaceable one. One
   * statement, so a concurrent save cannot slip between the check and the write.
   */
  @Modifying
  @Query(
      value =
          """
          INSERT INTO video_transcript_translation AS t
                 (transcript_id, target_language, engine, segments, words, created_at)
          VALUES (:transcriptId, :targetLanguage, :engine, CAST(:segments AS jsonb),
                  CAST(:words AS jsonb), :createdAt)
          ON CONFLICT ON CONSTRAINT uq_video_transcript_translation DO UPDATE
             SET engine = EXCLUDED.engine,
                 segments = EXCLUDED.segments,
                 words = EXCLUDED.words,
                 created_at = EXCLUDED.created_at,
                 contributed_by_learner_id = NULL
           WHERE t.engine = :replaceableEngine
          """,
      nativeQuery = true)
  int insertOrReplace(
      @Param("transcriptId") Long transcriptId,
      @Param("targetLanguage") String targetLanguage,
      @Param("engine") String engine,
      @Param("segments") String segments,
      @Param("words") String words,
      @Param("createdAt") Instant createdAt,
      @Param("replaceableEngine") String replaceableEngine);
}
