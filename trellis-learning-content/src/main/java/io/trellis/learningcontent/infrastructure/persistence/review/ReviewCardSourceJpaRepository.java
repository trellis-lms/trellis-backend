package io.trellis.learningcontent.infrastructure.persistence.review;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code review_card_source} (ADR 0004). */
public interface ReviewCardSourceJpaRepository extends JpaRepository<ReviewCardSourceEntity, Long> {

  /** {@code uq_review_card_source} decides, so a sentence saved twice at once lands once. */
  @Query(
      value =
          """
          INSERT INTO review_card_source
                 (card_id, learner_id, sentence, youtube_video_id, transcript_id,
                  segment_start_ms, segment_end_ms, created_at)
          VALUES (:cardId, :learnerId, :sentence, :videoId, :transcriptId,
                  :startMs, :endMs, :createdAt)
          ON CONFLICT ON CONSTRAINT uq_review_card_source DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  List<Long> insertIfAbsent(
      @Param("cardId") long cardId,
      @Param("learnerId") long learnerId,
      @Param("sentence") String sentence,
      @Param("videoId") String videoId,
      @Param("transcriptId") Long transcriptId,
      @Param("startMs") long startMs,
      @Param("endMs") long endMs,
      @Param("createdAt") Instant createdAt);

  @Query(
      value =
          """
          SELECT s.* FROM review_card_source s
           WHERE s.id = :id AND s.card_id = :cardId AND s.learner_id = :learnerId
          """,
      nativeQuery = true)
  Optional<ReviewCardSourceEntity> findOwned(
      @Param("id") long id, @Param("cardId") long cardId, @Param("learnerId") long learnerId);

  @Query(
      value =
          """
          SELECT s.* FROM review_card_source s
           WHERE s.card_id = :cardId AND s.youtube_video_id = :videoId
             AND s.segment_start_ms = :startMs
          """,
      nativeQuery = true)
  Optional<ReviewCardSourceEntity> findSame(
      @Param("cardId") long cardId,
      @Param("videoId") String videoId,
      @Param("startMs") long startMs);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM review_card_source WHERE id = :id", nativeQuery = true)
  int deleteById(@Param("id") long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "DELETE FROM review_card_source WHERE card_id = :cardId AND learner_id = :learnerId",
      nativeQuery = true)
  int deleteOfCard(@Param("cardId") long cardId, @Param("learnerId") long learnerId);

  @Query(
      value = "SELECT count(*) FROM review_card_source s WHERE s.card_id = :cardId",
      nativeQuery = true)
  int countOfCard(@Param("cardId") long cardId);

  @Query(
      value =
          """
          SELECT s.* FROM review_card_source s
           WHERE s.card_id IN (:cardIds) AND s.learner_id = :learnerId
           ORDER BY s.card_id, s.created_at, s.id
          """,
      nativeQuery = true)
  List<ReviewCardSourceEntity> ofCards(
      @Param("cardIds") Collection<Long> cardIds, @Param("learnerId") long learnerId);
}
