package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_device_event} (ADR 0004). */
public interface ExamDeviceEventJpaRepository extends JpaRepository<ExamDeviceEventEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_device_event
                 (attempt_id, round_id, student_id, guest_id, kind, session_id, device_hash, actor_id,
                  reason, created_at)
          VALUES (CAST(:attemptId AS bigint), :roundId, CAST(:studentId AS bigint),
                  CAST(:guestId AS bigint), :kind, CAST(:sessionId AS bigint),
                  CAST(:deviceHash AS varchar), CAST(:actorId AS bigint), CAST(:reason AS varchar), :now)
          """,
      nativeQuery = true)
  void insert(
      @Param("attemptId") Long attemptId,
      @Param("roundId") Long roundId,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("kind") String kind,
      @Param("sessionId") Long sessionId,
      @Param("deviceHash") String deviceHash,
      @Param("actorId") Long actorId,
      @Param("reason") String reason,
      @Param("now") Instant now);
}
