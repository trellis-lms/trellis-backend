package io.trellis.assessment.infrastructure.persistence.grading;

import org.springframework.data.jpa.repository.JpaRepository;

/** Native SQL over {@code exam_release} (ADR 0004). */
public interface ExamReleaseJpaRepository extends JpaRepository<ExamReleaseEntity, Long> {}
