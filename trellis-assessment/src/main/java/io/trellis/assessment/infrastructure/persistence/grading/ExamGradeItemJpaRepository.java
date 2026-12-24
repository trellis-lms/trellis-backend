package io.trellis.assessment.infrastructure.persistence.grading;

import org.springframework.data.jpa.repository.JpaRepository;

/** Native SQL over {@code exam_grade_item} (ADR 0004). */
public interface ExamGradeItemJpaRepository extends JpaRepository<ExamGradeItemEntity, Long> {}
