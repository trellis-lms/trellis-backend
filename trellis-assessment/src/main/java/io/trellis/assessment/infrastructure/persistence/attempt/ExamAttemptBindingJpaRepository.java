package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_attempt_binding} (ADR 0004). */
public interface ExamAttemptBindingJpaRepository
    extends JpaRepository<ExamAttemptBindingEntity, Long> {
  @Query(
      value =
          """
          SELECT b.* FROM exam_attempt_binding b WHERE b.attempt_id = :attemptId
          """,
      nativeQuery = true)
  Optional<ExamAttemptBindingEntity> ofAttempt(@Param("attemptId") Long attemptId);

  @Query(
      value =
          """
          SELECT b.* FROM exam_attempt_binding b
           WHERE b.attempt_id = ANY(CAST(:attemptIds AS bigint[]))
          """,
      nativeQuery = true)
  List<ExamAttemptBindingEntity> ofAttempts(@Param("attemptIds") Long[] attemptIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_attempt_binding
             SET session_id = CAST(:sessionId AS bigint),
                 device_hash = CAST(:deviceHash AS varchar),
                 recovery_granted_at = NULL,
                 recovery_granted_by = NULL,
                 updated_at = :now
           WHERE attempt_id = :attemptId
          """,
      nativeQuery = true)
  int rebind(
      @Param("attemptId") Long attemptId,
      @Param("sessionId") Long sessionId,
      @Param("deviceHash") String deviceHash,
      @Param("now") Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_attempt_binding
             SET recovery_granted_at = :now, recovery_granted_by = :actorId, updated_at = :now
           WHERE attempt_id = :attemptId
          """,
      nativeQuery = true)
  int grantRecovery(
      @Param("attemptId") Long attemptId,
      @Param("actorId") Long actorId,
      @Param("now") Instant now);
}
