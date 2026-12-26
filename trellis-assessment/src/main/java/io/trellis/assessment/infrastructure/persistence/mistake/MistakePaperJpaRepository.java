package io.trellis.assessment.infrastructure.persistence.mistake;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code mistake_paper} (ADR 0004). */
public interface MistakePaperJpaRepository extends JpaRepository<MistakePaperEntity, Long> {
  @Modifying(flushAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO mistake_paper (attempt_id, round_id, learner_id, partial, key_from,
                 responses_from, explanations_from)
          SELECT r."attemptId", r."roundId", r."learnerId", r.partial, r."keyFrom",
                 r."responsesFrom", r."explanationsFrom"
            FROM jsonb_to_recordset(CAST(:papers AS jsonb)) AS r(
                 "attemptId" bigint, "roundId" bigint, "learnerId" bigint, partial boolean,
                 "keyFrom" timestamptz, "responsesFrom" timestamptz,
                 "explanationsFrom" timestamptz)
          ON CONFLICT (attempt_id) DO UPDATE
             SET partial = EXCLUDED.partial, key_from = EXCLUDED.key_from,
                 responses_from = EXCLUDED.responses_from,
                 explanations_from = EXCLUDED.explanations_from
          """,
      nativeQuery = true)
  void upsert(@Param("papers") String papers);

  @Query(
      value =
          """
          SELECT p.attempt_id AS "attemptId", p.learner_id AS "learnerId"
            FROM mistake_paper p
           WHERE p.round_id = :roundId
           ORDER BY p.attempt_id
          """,
      nativeQuery = true)
  List<PaperRow> ofRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT a.id FROM exam_attempt a
           WHERE a.student_id IS NOT NULL
             AND EXISTS (SELECT 1 FROM exam_release x WHERE x.attempt_id = a.id)
             AND NOT EXISTS (SELECT 1 FROM mistake_paper p WHERE p.attempt_id = a.id)
           ORDER BY a.id
           LIMIT :size
          """,
      nativeQuery = true)
  List<Long> unrecorded(@Param("size") int size);

  /** Counted by exam, so the number says nothing about how many answers were wrong. */
  @Query(
      value =
          """
          SELECT count(DISTINCT a.round_id)
            FROM exam_attempt a
            JOIN exam_round r ON r.id = a.round_id
            LEFT JOIN exam_round_participant s
                   ON s.round_id = a.round_id AND s.student_id = a.student_id
            LEFT JOIN mistake_paper p ON p.attempt_id = a.id
           WHERE a.student_id = :learnerId AND a.state <> 'RUNNING' AND r.state <> 'CANCELLED'
             AND s.restricted_at IS NULL AND s.invalidated_at IS NULL
             AND (p.key_from IS NULL OR p.key_from > :now OR p.partial)
          """,
      nativeQuery = true)
  long hiddenExams(@Param("learnerId") Long learnerId, @Param("now") Instant now);

  interface PaperRow {
    Long getAttemptId();

    Long getLearnerId();
  }
}
