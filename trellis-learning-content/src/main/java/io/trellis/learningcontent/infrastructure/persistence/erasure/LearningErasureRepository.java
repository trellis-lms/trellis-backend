package io.trellis.learningcontent.infrastructure.persistence.erasure;

import io.trellis.learningcontent.infrastructure.persistence.video.VideoLearnerEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the rows an account erasure touches (ADR 0004). */
public interface LearningErasureRepository extends Repository<VideoLearnerEntity, Long> {

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT EXISTS (SELECT 1 FROM video_learner WHERE user_id = :userId)
              OR EXISTS (SELECT 1 FROM course WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM video_lesson WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM video_assignment WHERE owner_id = :userId)
              OR EXISTS (SELECT 1 FROM video_assignment_progress WHERE student_id = :userId)
          """)
  boolean holdsData(long userId);

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT CAST(id AS text) FROM review_card WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId) ORDER BY id
          """)
  List<String> cardIds(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM review_log WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deleteReviewLog(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM review_card_source WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deleteCardSources(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM review_card WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deleteCards(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_practice_blank WHERE answer_id IN
            (SELECT a.id FROM video_practice_answer a JOIN video_learner l ON l.id = a.learner_id
              WHERE l.user_id = :userId)
          """)
  void deletePracticeBlanks(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_practice_answer WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deletePracticeAnswers(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_note WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deleteNotes(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          WITH removed AS (DELETE FROM video_library_entry WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
                             RETURNING youtube_video_id)
          UPDATE video_source v SET learner_count = greatest(v.learner_count - g.n, 0)
            FROM (SELECT youtube_video_id, count(*) AS n FROM removed GROUP BY youtube_video_id) g
           WHERE v.youtube_video_id = g.youtube_video_id
          """)
  void deleteLibrary(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_study_day WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deleteVideoStudyDays(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM practice_study_day WHERE learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void deletePracticeStudyDays(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_transcript_request_usage WHERE user_id = :userId
          """)
  void deleteTranscriptUsage(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_translation_request_usage WHERE user_id = :userId
          """)
  void deleteTranslationUsage(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE video_transcript_translation SET contributed_by_learner_id = NULL
           WHERE contributed_by_learner_id IN (SELECT id FROM video_learner WHERE user_id = :userId)
          """)
  void forgetContributor(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM video_learner WHERE user_id = :userId
          """)
  void deleteLearner(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE video_assignment SET cancelled_at = :now, version = version + 1
           WHERE owner_id = :userId AND cancelled_at IS NULL AND due_at > :now
          """)
  void cancelAssignments(long userId, Instant now);
}
