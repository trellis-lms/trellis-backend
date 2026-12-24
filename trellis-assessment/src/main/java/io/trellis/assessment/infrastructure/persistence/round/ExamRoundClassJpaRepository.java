package io.trellis.assessment.infrastructure.persistence.round;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_class} (ADR 0004). */
public interface ExamRoundClassJpaRepository extends JpaRepository<ExamRoundClassEntity, Long> {
  @Query(
      value =
          """
          SELECT c.* FROM exam_round_class c
           WHERE c.round_id = ANY(CAST(:roundIds AS bigint[]))
           ORDER BY c.round_id, c.class_id
          """,
      nativeQuery = true)
  List<ExamRoundClassEntity> ofRounds(@Param("roundIds") Long[] roundIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM exam_round_class WHERE round_id = :roundId", nativeQuery = true)
  void deleteOfRound(@Param("roundId") Long roundId);
}
