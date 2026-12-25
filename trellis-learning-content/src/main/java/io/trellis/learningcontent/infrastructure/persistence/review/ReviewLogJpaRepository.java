package io.trellis.learningcontent.infrastructure.persistence.review;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over the append-only {@code review_log} (ADR 0004). */
public interface ReviewLogJpaRepository extends JpaRepository<ReviewLogEntity, Long> {

  @Query(
      value =
          """
          SELECT l.* FROM review_log l
           WHERE l.learner_id = :learnerId AND l.client_review_id = :clientReviewId
          """,
      nativeQuery = true)
  Optional<ReviewLogEntity> findByClientId(
      @Param("learnerId") long learnerId, @Param("clientReviewId") String clientReviewId);

  /**
   * A retry that raced past the lookup meets {@code uq_review_log_client} here and gets no id: the
   * caller then replays the stored answer instead of failing the transaction.
   */
  @Query(
      value =
          """
          INSERT INTO review_log
                 (learner_id, card_id, client_review_id, card_type, word, rating, state_before,
                  state_after, reviewed_at, study_date, elapsed_days, scheduled_days, due_after,
                  duration_ms, algorithm_version, schedule_before, version_after, undone_at)
          VALUES (:learnerId, :cardId, :clientReviewId, :cardType, :word, :rating, :stateBefore,
                  :stateAfter, :reviewedAt, :studyDate, :elapsedDays, :scheduledDays, :dueAfter,
                  :durationMs, :algorithmVersion, CAST(:scheduleBefore AS jsonb), :versionAfter,
                  NULL)
          ON CONFLICT (learner_id, client_review_id) DO NOTHING
          RETURNING id
          """,
      nativeQuery = true)
  List<Long> insertIfAbsent(
      @Param("learnerId") long learnerId,
      @Param("cardId") long cardId,
      @Param("clientReviewId") String clientReviewId,
      @Param("cardType") String cardType,
      @Param("word") String word,
      @Param("rating") String rating,
      @Param("stateBefore") String stateBefore,
      @Param("stateAfter") String stateAfter,
      @Param("reviewedAt") Instant reviewedAt,
      @Param("studyDate") LocalDate studyDate,
      @Param("elapsedDays") BigDecimal elapsedDays,
      @Param("scheduledDays") int scheduledDays,
      @Param("dueAfter") Instant dueAfter,
      @Param("durationMs") int durationMs,
      @Param("algorithmVersion") String algorithmVersion,
      @Param("scheduleBefore") String scheduleBefore,
      @Param("versionAfter") long versionAfter);

  /** Served by {@code ix_review_log_learner_time}. */
  @Query(
      value =
          """
          SELECT l.* FROM review_log l
           WHERE l.learner_id = :learnerId
           ORDER BY l.reviewed_at DESC, l.id DESC
           LIMIT 1
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ReviewLogEntity> lockNewest(@Param("learnerId") long learnerId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value = "UPDATE review_log SET undone_at = :undoneAt WHERE id = :id AND undone_at IS NULL",
      nativeQuery = true)
  int markUndone(@Param("id") long id, @Param("undoneAt") Instant undoneAt);

  /** One row of three counts, served by {@code ix_review_log_learner_day}. */
  @Query(
      value =
          """
          SELECT count(*) FILTER (WHERE l.state_before = 'NEW') AS "newDone",
                 count(*) FILTER (WHERE l.state_before = 'NEW' AND l.card_type = 'SENTENCE')
                     AS "newSentencesDone",
                 count(*) FILTER (WHERE l.state_before = 'REVIEW') AS "reviewsDone"
            FROM review_log l
           WHERE l.learner_id = :learnerId AND l.study_date = :studyDate
             AND l.undone_at IS NULL
          """,
      nativeQuery = true)
  DayCountsRow countsOn(
      @Param("learnerId") long learnerId, @Param("studyDate") LocalDate studyDate);

  @Query(
      value =
          """
          SELECT l.* FROM review_log l
           WHERE l.card_id = :cardId AND l.learner_id = :learnerId AND l.undone_at IS NULL
           ORDER BY l.reviewed_at, l.id
          """,
      nativeQuery = true)
  List<ReviewLogEntity> ofCard(@Param("cardId") long cardId, @Param("learnerId") long learnerId);

  /**
   * The study days with a review answer, a practice answer or an own-set run, at most one row each;
   * served by {@code ix_review_log_learner_day}, {@code ix_video_practice_answer_learner_day} and
   * {@code ux_practice_study_day}.
   */
  @Query(
      value =
          """
          SELECT l.study_date AS "day" FROM review_log l
           WHERE l.learner_id = :learnerId AND l.study_date BETWEEN :from AND :to
             AND l.undone_at IS NULL
           UNION
          SELECT a.study_date FROM video_practice_answer a
           WHERE a.learner_id = :learnerId AND a.study_date BETWEEN :from AND :to
           UNION
          SELECT p.study_date FROM practice_study_day p
           WHERE p.learner_id = :learnerId AND p.study_date BETWEEN :from AND :to
          """,
      nativeQuery = true)
  List<StudyDayRow> studyDays(
      @Param("learnerId") long learnerId, @Param("from") LocalDate from, @Param("to") LocalDate to);

  @Query(
      value =
          """
          SELECT count(*) AS "answers",
                 count(*) FILTER (WHERE l.rating IN ('GOOD', 'EASY')) AS "known"
            FROM review_log l
           WHERE l.learner_id = :learnerId AND l.study_date BETWEEN :from AND :to
             AND l.state_before = 'REVIEW' AND l.undone_at IS NULL
          """,
      nativeQuery = true)
  RetentionRow retention(
      @Param("learnerId") long learnerId, @Param("from") LocalDate from, @Param("to") LocalDate to);

  /** Served by {@code ix_review_log_learner_time}: a bounded scan, newest first. */
  @Query(
      value =
          """
          SELECT percentile_cont(0.5) WITHIN GROUP (ORDER BY n.duration_ms)
            FROM (SELECT l.duration_ms FROM review_log l
                   WHERE l.learner_id = :learnerId AND l.undone_at IS NULL
                   ORDER BY l.reviewed_at DESC, l.id DESC
                   LIMIT :newest) n
          """,
      nativeQuery = true)
  Double medianDurationMs(@Param("learnerId") long learnerId, @Param("newest") int newest);

  @Query(
      value =
          """
          SELECT l.study_date AS "day",
                 count(*) AS "answers",
                 count(*) FILTER (WHERE l.rating = 'AGAIN') AS "again",
                 count(*) FILTER (WHERE l.rating = 'HARD') AS "hard",
                 count(*) FILTER (WHERE l.rating = 'GOOD') AS "good",
                 count(*) FILTER (WHERE l.rating = 'EASY') AS "easy",
                 sum(l.duration_ms) AS "durationMs"
            FROM review_log l
           WHERE l.learner_id = :learnerId AND l.study_date BETWEEN :from AND :to
             AND l.undone_at IS NULL
           GROUP BY l.study_date
          """,
      nativeQuery = true)
  List<DayAnswersRow> answersByDay(
      @Param("learnerId") long learnerId, @Param("from") LocalDate from, @Param("to") LocalDate to);

  interface StudyDayRow {
    LocalDate getDay();
  }

  interface RetentionRow {
    Long getAnswers();

    Long getKnown();
  }

  interface DayAnswersRow {
    LocalDate getDay();

    Long getAnswers();

    Long getAgain();

    Long getHard();

    Long getGood();

    Long getEasy();

    Long getDurationMs();
  }

  interface DayCountsRow {
    Long getNewDone();

    Long getNewSentencesDone();

    Long getReviewsDone();
  }
}
