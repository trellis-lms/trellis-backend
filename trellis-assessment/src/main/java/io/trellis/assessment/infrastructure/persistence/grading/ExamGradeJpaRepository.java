package io.trellis.assessment.infrastructure.persistence.grading;

import org.springframework.data.jpa.repository.JpaRepository;

/** Native SQL over {@code exam_grade} (ADR 0004). */
public interface ExamGradeJpaRepository extends JpaRepository<ExamGradeEntity, Long> {}
