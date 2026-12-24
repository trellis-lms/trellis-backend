package io.trellis.assessment.infrastructure.persistence.round;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_student} (ADR 0004). */
public interface ExamRoundStudentJpaRepository extends JpaRepository<ExamRoundStudentEntity, Long> {
  @Query(
      value =
          """
          SELECT s.* FROM exam_round_student s
           WHERE s.round_id = ANY(CAST(:roundIds AS bigint[]))
           ORDER BY s.round_id, s.student_id
          """,
      nativeQuery = true)
  List<ExamRoundStudentEntity> ofRounds(@Param("roundIds") Long[] roundIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(value = "DELETE FROM exam_round_student WHERE round_id = :roundId", nativeQuery = true)
  void deleteOfRound(@Param("roundId") Long roundId);
}
