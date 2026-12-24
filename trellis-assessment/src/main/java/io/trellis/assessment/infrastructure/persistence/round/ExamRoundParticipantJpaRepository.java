package io.trellis.assessment.infrastructure.persistence.round;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_participant} (ADR 0004). */
public interface ExamRoundParticipantJpaRepository
    extends JpaRepository<ExamRoundParticipantEntity, Long> {
  @Query(
      value =
          """
          SELECT p.* FROM exam_round_participant p
           WHERE p.round_id = ANY(CAST(:roundIds AS bigint[]))
           ORDER BY p.round_id, p.id
          """,
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofRounds(@Param("roundIds") Long[] roundIds);

  @Query(
      value = "SELECT p.* FROM exam_round_participant p WHERE p.round_id = :roundId ORDER BY p.id",
      nativeQuery = true)
  List<ExamRoundParticipantEntity> ofRound(@Param("roundId") Long roundId);

  @Query(
      value =
          """
          SELECT count(*) FILTER (WHERE p.started_at IS NOT NULL) AS "started",
                 count(*) FILTER (WHERE p.started_at IS NOT NULL AND p.restricted_at IS NULL
                                    AND p.invalidated_at IS NULL) AS "taking"
            FROM exam_round_participant p
           WHERE p.round_id = :roundId
          """,
      nativeQuery = true)
  CountRow countsOf(@Param("roundId") Long roundId);

  interface CountRow {
    Long getStarted();

    Long getTaking();
  }
}
