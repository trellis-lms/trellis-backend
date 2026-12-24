package io.trellis.assessment.infrastructure.persistence.attempt;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_attempt_answer} (ADR 0004). */
public interface ExamAttemptAnswerJpaRepository
    extends JpaRepository<ExamAttemptAnswerEntity, Long> {
  @Query(
      value = "SELECT a.* FROM exam_attempt_answer a WHERE a.attempt_id = :attemptId ORDER BY a.id",
      nativeQuery = true)
  List<ExamAttemptAnswerEntity> ofAttempt(@Param("attemptId") Long attemptId);
}
