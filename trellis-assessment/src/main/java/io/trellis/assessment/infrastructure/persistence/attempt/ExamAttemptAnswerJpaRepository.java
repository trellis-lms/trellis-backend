package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_attempt_answer} (ADR 0004). */
public interface ExamAttemptAnswerJpaRepository
    extends JpaRepository<ExamAttemptAnswerEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_attempt_answer
                 (attempt_id, question_revision_id, response, version, saved_at)
          VALUES (:attemptId, :questionRevisionId, CAST(:response AS jsonb), :version, :savedAt)
          ON CONFLICT (attempt_id, question_revision_id)
          DO UPDATE SET response = EXCLUDED.response, version = EXCLUDED.version,
                        saved_at = EXCLUDED.saved_at
          """,
      nativeQuery = true)
  void upsert(
      @Param("attemptId") Long attemptId,
      @Param("questionRevisionId") Long questionRevisionId,
      @Param("response") String response,
      @Param("version") long version,
      @Param("savedAt") Instant savedAt);

  @Query(
      value = "SELECT a.* FROM exam_attempt_answer a WHERE a.attempt_id = :attemptId ORDER BY a.id",
      nativeQuery = true)
  List<ExamAttemptAnswerEntity> ofAttempt(@Param("attemptId") Long attemptId);

  @Query(
      value =
          """
          SELECT a.* FROM exam_attempt_answer a
           WHERE a.attempt_id = ANY(CAST(:attemptIds AS bigint[]))
           ORDER BY a.id
          """,
      nativeQuery = true)
  List<ExamAttemptAnswerEntity> ofAttempts(@Param("attemptIds") Long[] attemptIds);
}
