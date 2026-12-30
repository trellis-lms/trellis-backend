package io.trellis.assessment.infrastructure.persistence.round;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round} (ADR 0004). */
public interface ExamRoundJpaRepository extends JpaRepository<ExamRoundEntity, Long> {
  @Query(value = "SELECT r.* FROM exam_round r WHERE r.id = :id FOR UPDATE", nativeQuery = true)
  Optional<ExamRoundEntity> lockById(@Param("id") Long id);

  @Query(value = "SELECT r.* FROM exam_round r WHERE r.id = :id FOR SHARE", nativeQuery = true)
  Optional<ExamRoundEntity> shareById(@Param("id") Long id);

  @Query(
      value =
          """
          SELECT r.* FROM exam_round r
           WHERE (r.state = 'SCHEDULED'
                  AND (r.opens_at IS NULL OR r.opens_at <= :now OR r.closes_at <= :now))
              OR (r.state = 'OPEN' AND r.closes_at <= :now)
           ORDER BY r.id
           LIMIT :limit
             FOR UPDATE SKIP LOCKED
          """,
      nativeQuery = true)
  List<ExamRoundEntity> lockDue(@Param("now") Instant now, @Param("limit") int limit);

  @Query(
      value =
          """
          SELECT r.* FROM exam_round_class c
            JOIN exam_round r ON r.id = c.round_id
           WHERE c.class_id = :classId
             AND r.state IN ('SCHEDULED', 'OPEN')
             AND (r.closes_at IS NULL OR r.closes_at > :now)
           ORDER BY r.id
          """,
      nativeQuery = true)
  List<ExamRoundEntity> unfinishedOfClass(
      @Param("classId") Long classId, @Param("now") Instant now);

  @Query(
      value =
          """
          -- Each way into a round is found by its own index. A link seat has no audience to match.
          WITH given AS (
            SELECT c.round_id, 'CLASSES' AS audience FROM exam_round_class c
             WHERE c.class_id = ANY(CAST(:classIds AS bigint[]))
            UNION ALL
            SELECT s.round_id, 'STUDENTS' FROM exam_round_student s
             WHERE s.student_id = :studentId
            UNION ALL
            SELECT p.round_id, CAST(NULL AS text) FROM exam_round_participant p
             WHERE p.student_id = :studentId AND p.entry = 'LINK')
          SELECT r.* FROM exam_round r
           WHERE r.state NOT IN ('DRAFT', 'CANCELLED')
             AND EXISTS (SELECT 1 FROM given g
                          WHERE g.round_id = r.id
                            AND (g.audience IS NULL OR g.audience = r.audience))
           ORDER BY r.id
          """,
      nativeQuery = true)
  List<ExamRoundEntity> givenTo(
      @Param("studentId") Long studentId, @Param("classIds") Long[] classIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_round
             SET name = :#{#row.name},
                 mode = :#{#row.mode.name()},
                 state = :#{#row.state.name()},
                 audience = :#{#row.audience.name()},
                 opens_at = :#{#row.opensAt},
                 closes_at = :#{#row.closesAt},
                 due_at = :#{#row.dueAt},
                 late_policy = :#{#row.latePolicy.name()},
                 duration_minutes = :#{#row.durationMinutes},
                 max_attempts = :#{#row.maxAttempts},
                 shuffle_questions = :#{#row.shuffleQuestions},
                 shuffle_options = :#{#row.shuffleOptions},
                 require_full_screen = :#{#row.requireFullScreen},
                 leave_limit = :#{#row.leaveLimit},
                 score_release = :#{#row.scoreRelease.name()},
                 responses_release = :#{#row.responsesRelease.name()},
                 answers_release = :#{#row.answersRelease.name()},
                 explanations_release = :#{#row.explanationsRelease.name()},
                 marks_release = :#{#row.marksRelease.name()},
                 threshold = :#{#row.threshold},
                 hide_incorrect_answers = :#{#row.hideIncorrectAnswers},
                 instructions = CAST(:instructions AS jsonb),
                 notice = CAST(:notice AS jsonb),
                 paper_header = :#{#row.paperHeader},
                 statement_scoring = :#{#row.statementScoring.name()},
                 release_at_hand_in = :#{#row.releaseAtHandIn},
                 published_at = :#{#row.publishedAt},
                 closed_at = :#{#row.closedAt},
                 version = :#{#row.version},
                 updated_at = :#{#row.updatedAt}
           WHERE id = :#{#row.id}
             AND version = :#{#row.version} - 1
          """,
      nativeQuery = true)
  int updateIfVersionMatches(
      @Param("row") ExamRoundEntity row,
      @Param("instructions") String instructions,
      @Param("notice") String notice);

  @Query(
      value =
          """
          SELECT r.id AS "roundId", r.question_set_id AS "questionSetId",
                 r.question_set_revision AS "revision", v.title AS "title",
                 v.question_count AS "questionCount", v.total_points AS "totalPoints"
            FROM exam_round r
            JOIN question_set_revision v
              ON v.question_set_id = r.question_set_id AND v.number = r.question_set_revision
           WHERE r.id = ANY(CAST(:roundIds AS bigint[]))
          """,
      nativeQuery = true)
  List<ExamRow> examsOf(@Param("roundIds") Long[] roundIds);

  interface ExamRow {
    Long getRoundId();

    Long getQuestionSetId();

    Integer getRevision();

    String getTitle();

    Integer getQuestionCount();

    java.math.BigDecimal getTotalPoints();
  }

  @Query(
      value =
          """
          SELECT EXISTS (SELECT 1 FROM exam_round r
                          WHERE r.question_set_id = :questionSetId
                            AND r.state IN ('SCHEDULED', 'OPEN')
                            AND (r.closes_at IS NULL OR r.closes_at > :now))
          """,
      nativeQuery = true)
  boolean usesExam(@Param("questionSetId") Long questionSetId, @Param("now") Instant now);
}
