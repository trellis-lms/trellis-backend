package io.trellis.learningcontent.infrastructure.persistence.video;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code video_learner} (ADR 0004). */
public interface VideoLearnerJpaRepository extends JpaRepository<VideoLearnerEntity, Long> {

  @Query(
      value =
          """
          SELECT l.* FROM video_learner l
           WHERE l.user_id = :userId
          """,
      nativeQuery = true)
  Optional<VideoLearnerEntity> findByUserId(@Param("userId") Long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_learner
                 (user_id, time_zone, sentence_cards_automatic, sentence_cards_per_day,
                  created_at, updated_at, version)
          VALUES (:userId, :timeZone, :sentenceCardsAutomatic, :sentenceCardsPerDay,
                  :now, :now, 1)
          ON CONFLICT ON CONSTRAINT uq_video_learner_user_id DO NOTHING
          """,
      nativeQuery = true)
  int insertIfAbsent(
      @Param("userId") Long userId,
      @Param("timeZone") String timeZone,
      @Param("sentenceCardsAutomatic") boolean sentenceCardsAutomatic,
      @Param("sentenceCardsPerDay") int sentenceCardsPerDay,
      @Param("now") Instant now);

  /**
   * Overwrites the learner's time zone. There is no version predicate on purpose: the request
   * carries no version (no {@code If-Match}), and a version read in the same transaction would
   * guard nothing while turning two quick saves into a spurious conflict; the last save wins. The
   * version still moves, so writers that do compare it see the change.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_learner
             SET time_zone = :timeZone,
                 updated_at = :updatedAt,
                 version = version + 1
           WHERE id = :id
          """,
      nativeQuery = true)
  int overwriteTimeZone(
      @Param("id") Long id,
      @Param("timeZone") String timeZone,
      @Param("updatedAt") Instant updatedAt);

  /**
   * The review settings screen sends the version it read ({@code If-Match}), so this one guards.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE video_learner
             SET sentence_cards_automatic = :automatic,
                 sentence_cards_per_day = :perDay,
                 daily_goal_minutes = :goalMinutes,
                 updated_at = :updatedAt,
                 version = version + 1
           WHERE id = :id AND version = :expectedVersion
          """,
      nativeQuery = true)
  int updateStudySettings(
      @Param("id") Long id,
      @Param("automatic") boolean automatic,
      @Param("perDay") int perDay,
      @Param("goalMinutes") int goalMinutes,
      @Param("updatedAt") Instant updatedAt,
      @Param("expectedVersion") long expectedVersion);
}
