package io.trellis.assessment.infrastructure.persistence.grading;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_grade} (ADR 0004). */
public interface ExamGradeJpaRepository extends JpaRepository<ExamGradeEntity, Long> {
  @Query(
      value =
          """
          SELECT DISTINCT ON (x.attempt_id) x.* FROM exam_grade x
           WHERE x.attempt_id = ANY(CAST(:attemptIds AS bigint[]))
           ORDER BY x.attempt_id, x.number DESC
          """,
      nativeQuery = true)
  List<ExamGradeEntity> currentOf(@Param("attemptIds") Long[] attemptIds);

  @Query(
      value = "SELECT x.* FROM exam_grade x WHERE x.attempt_id = :attemptId ORDER BY x.number DESC",
      nativeQuery = true)
  List<ExamGradeEntity> ofAttempt(@Param("attemptId") Long attemptId);
}
