package io.trellis.assessment.infrastructure.persistence.round;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_round_reminder} (ADR 0004). */
public interface ExamRoundReminderJpaRepository
    extends JpaRepository<ExamRoundReminderEntity, Long> {
  @Query(
      value =
          """
          SELECT m.* FROM exam_round_reminder m
           WHERE m.round_id = :roundId
           ORDER BY m.id DESC
          """,
      nativeQuery = true)
  List<ExamRoundReminderEntity> ofRound(@Param("roundId") Long roundId);
}
