package io.trellis.assessment.infrastructure.persistence.grading;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_release} (ADR 0004). */
public interface ExamReleaseJpaRepository extends JpaRepository<ExamReleaseEntity, Long> {
  @Query(
      value =
          """
          SELECT DISTINCT ON (x.attempt_id) x.* FROM exam_release x
           WHERE x.attempt_id = ANY(CAST(:attemptIds AS bigint[]))
           ORDER BY x.attempt_id, x.number DESC
          """,
      nativeQuery = true)
  List<ExamReleaseEntity> latestOf(@Param("attemptIds") Long[] attemptIds);
}
