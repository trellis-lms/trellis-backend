package io.trellis.assessment.infrastructure.persistence.selfstudy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code self_study_set} (ADR 0004). */
public interface SelfStudySetJpaRepository extends JpaRepository<SelfStudySetEntity, Long> {
  /**
   * The turns of every run: the statements of one question answered apart count as one, known only
   * when every one was, as {@code PracticeRun.outcomes} has them.
   */
  String TURNS =
      """
      SELECT t.run_id, t.question_id, bool_and(t.is_known) AS is_known, max(t.position) AS position
        FROM self_study_run_answer t
       GROUP BY t.run_id, t.question_id,
                CASE WHEN t.statement_id IS NULL THEN t.position ELSE -1 END
      """;

  @Query(
      value = "SELECT s.* FROM self_study_set s WHERE s.id = :id AND s.learner_id = :learnerId",
      nativeQuery = true)
  Optional<SelfStudySetEntity> findOwned(@Param("id") Long id, @Param("learnerId") Long learnerId);

  @Query(
      value =
          """
          SELECT s.* FROM self_study_set s
           WHERE s.id = :id AND s.learner_id = :learnerId
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<SelfStudySetEntity> lockOwned(@Param("id") Long id, @Param("learnerId") Long learnerId);

  @Query(
      value = "SELECT s.* FROM self_study_set s WHERE s.id = :id FOR UPDATE SKIP LOCKED",
      nativeQuery = true)
  Optional<SelfStudySetEntity> lockIfFree(@Param("id") Long id);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE self_study_set
             SET title = :title,
                 subject = :subject,
                 exam_text = :examText,
                 questions = CAST(:questions AS jsonb),
                 next_question_number = :nextQuestionNumber,
                 version = :version,
                 updated_at = :updatedAt,
                 activity_at = GREATEST(activity_at, :updatedAt)
           WHERE id = :id AND version = :version - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("id") Long id,
      @Param("title") String title,
      @Param("subject") String subject,
      @Param("examText") String examText,
      @Param("questions") String questions,
      @Param("nextQuestionNumber") int nextQuestionNumber,
      @Param("version") long version,
      @Param("updatedAt") Instant updatedAt);

  // GREATEST ignores nulls, so a run without a score leaves the best one as it is.
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE self_study_set
             SET activity_at = GREATEST(activity_at, :practisedAt),
                 last_practised_at = GREATEST(last_practised_at, :practisedAt),
                 best_score = GREATEST(best_score, CAST(:score AS integer))
           WHERE id = :id
          """,
      nativeQuery = true)
  void notePractice(
      @Param("id") Long id,
      @Param("practisedAt") Instant practisedAt,
      @Param("score") Integer score);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM self_study_set WHERE id = :id", nativeQuery = true)
  void deleteRow(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT count(*) AS "sets",
                 COALESCE(sum(jsonb_array_length(s.questions)), 0) AS "questions"
            FROM self_study_set s
           WHERE s.learner_id = :learnerId
          """,
      nativeQuery = true)
  TotalsRow totals(@Param("learnerId") Long learnerId);

  /** Questions the sets hold now whose latest turn was known. */
  @Query(
      value =
          """
          WITH latest AS (
              SELECT DISTINCT ON (r.set_id, a.question_id)
                     r.set_id,
                     a.question_id,
                     a.is_known AS known
                FROM self_study_run r
                     JOIN ("""
              + TURNS
              + """
              ) a ON a.run_id = r.id
               WHERE r.learner_id = :learnerId
               ORDER BY r.set_id, a.question_id,
                        r.practised_at DESC, r.id DESC, a.position DESC
          ), current AS (
              SELECT s.id AS set_id, q.value ->> 'id' AS question_id
                FROM self_study_set s
                     CROSS JOIN LATERAL jsonb_array_elements(s.questions) AS q(value)
               WHERE s.learner_id = :learnerId
          )
          SELECT count(*)
            FROM current c
            JOIN latest l ON l.set_id = c.set_id AND l.question_id = c.question_id
           WHERE l.known
          """,
      nativeQuery = true)
  long mastered(@Param("learnerId") Long learnerId);

  @Query(
      value =
          """
          SELECT r.set_id AS "setId",
                 a.question_id AS "questionId",
                 (array_agg(a.is_known
                            ORDER BY r.practised_at DESC, r.id DESC, a.position DESC))[1]
                     AS "latestKnown",
                 count(*) FILTER (WHERE NOT a.is_known) AS "misses"
            FROM self_study_run r
                 JOIN ("""
              + TURNS
              + """
                 ) a ON a.run_id = r.id
           WHERE r.set_id IN (:setIds)
           GROUP BY r.set_id, a.question_id
          """,
      nativeQuery = true)
  List<QuestionRecordRow> questionRecords(@Param("setIds") List<Long> setIds);

  interface TotalsRow {
    Long getSets();

    Long getQuestions();
  }

  interface QuestionRecordRow {
    Long getSetId();

    String getQuestionId();

    Boolean getLatestKnown();

    Long getMisses();
  }
}
