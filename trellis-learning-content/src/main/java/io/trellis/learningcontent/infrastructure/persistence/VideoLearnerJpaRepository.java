package io.trellis.learningcontent.infrastructure.persistence;

import io.trellis.learningcontent.infrastructure.persistence.entity.VideoLearnerEntity;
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
           WHERE l.subject = :subject
          """,
      nativeQuery = true)
  Optional<VideoLearnerEntity> findBySubject(@Param("subject") String subject);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO video_learner
                 (subject, time_zone, daily_new_limit, daily_review_limit,
                  current_streak, longest_streak, last_study_date, created_at, updated_at, version)
          VALUES (:subject, :timeZone, :dailyNewLimit, :dailyReviewLimit,
                  0, 0, NULL, :now, :now, 1)
          ON CONFLICT ON CONSTRAINT uq_video_learner_subject DO NOTHING
          """,
      nativeQuery = true)
  int insertIfAbsent(
      @Param("subject") String subject,
      @Param("timeZone") String timeZone,
      @Param("dailyNewLimit") int dailyNewLimit,
      @Param("dailyReviewLimit") int dailyReviewLimit,
      @Param("now") Instant now);

  /**
   * Overwrites the learner's own settings. There is no version predicate on purpose: the request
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
                 daily_new_limit = :dailyNewLimit,
                 daily_review_limit = :dailyReviewLimit,
                 updated_at = :updatedAt,
                 version = version + 1
           WHERE id = :id
          """,
      nativeQuery = true)
  int overwriteSettings(
      @Param("id") Long id,
      @Param("timeZone") String timeZone,
      @Param("dailyNewLimit") int dailyNewLimit,
      @Param("dailyReviewLimit") int dailyReviewLimit,
      @Param("updatedAt") Instant updatedAt);
}
