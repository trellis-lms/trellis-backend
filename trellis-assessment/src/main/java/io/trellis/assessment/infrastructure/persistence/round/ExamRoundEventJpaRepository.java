package io.trellis.assessment.infrastructure.persistence.round;

import org.springframework.data.jpa.repository.JpaRepository;

/** Append-only rows of {@code exam_round_event}. */
public interface ExamRoundEventJpaRepository extends JpaRepository<ExamRoundEventEntity, Long> {}
