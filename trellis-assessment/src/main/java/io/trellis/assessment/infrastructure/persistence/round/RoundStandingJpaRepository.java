package io.trellis.assessment.infrastructure.persistence.round;

import io.trellis.assessment.infrastructure.persistence.attempt.ExamAttemptEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Native reads over attempts and participants of many rounds (ADR 0004). */
public interface RoundStandingJpaRepository extends Repository<ExamAttemptEntity, Long> {

  @Query(
      value =
          """
          SELECT a.round_id AS "roundId",
                 a.student_id AS "studentId",
                 min(COALESCE(a.handed_in_at, a.deadline_at)) AS "handedInAt"
            FROM exam_attempt a
           WHERE a.round_id = ANY(:roundIds)
             AND a.student_id = ANY(:studentIds)
             AND (a.state <> 'RUNNING' OR a.deadline_at < :deadlineBefore)
           GROUP BY a.round_id, a.student_id
          """,
      nativeQuery = true)
  List<HandIn> findFirstHandIns(
      @Param("roundIds") Long[] roundIds,
      @Param("studentIds") Long[] studentIds,
      @Param("deadlineBefore") Instant deadlineBefore);

  @Query(
      value =
          """
          SELECT p.round_id AS "roundId",
                 p.student_id AS "studentId",
                 p.invalidated_at IS NOT NULL AS "voided"
            FROM exam_round_participant p
           WHERE p.round_id = ANY(:roundIds)
             AND p.student_id = ANY(:studentIds)
             AND (p.restricted_at IS NOT NULL OR p.invalidated_at IS NOT NULL)
          """,
      nativeQuery = true)
  List<Participant> findBarred(
      @Param("roundIds") Long[] roundIds, @Param("studentIds") Long[] studentIds);

  interface HandIn {
    Long getRoundId();

    Long getStudentId();

    Instant getHandedInAt();
  }

  interface Participant {
    Long getRoundId();

    Long getStudentId();

    boolean getVoided();
  }
}
