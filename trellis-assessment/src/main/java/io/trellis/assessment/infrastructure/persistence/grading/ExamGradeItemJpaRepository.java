package io.trellis.assessment.infrastructure.persistence.grading;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_grade_item} (ADR 0004). */
public interface ExamGradeItemJpaRepository extends JpaRepository<ExamGradeItemEntity, Long> {
  @Query(
      value = "SELECT i.* FROM exam_grade_item i WHERE i.grade_id = :gradeId ORDER BY i.id",
      nativeQuery = true)
  List<ExamGradeItemEntity> ofGrade(@Param("gradeId") Long gradeId);
}
