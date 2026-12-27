package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_device_lock} (ADR 0004). */
public interface ExamDeviceLockJpaRepository extends JpaRepository<ExamDeviceLockEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_device_lock (device_hash, student_id, guest_id, acquired_at, expires_at)
          VALUES (:deviceHash, CAST(:studentId AS bigint), CAST(:guestId AS bigint), :now, :expiresAt)
          ON CONFLICT (device_hash) WHERE released_at IS NULL DO NOTHING
          """,
      nativeQuery = true)
  int tryInsert(
      @Param("deviceHash") String deviceHash,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId,
      @Param("now") Instant now,
      @Param("expiresAt") Instant expiresAt);

  @Query(
      value =
          """
          SELECT l.* FROM exam_device_lock l
           WHERE l.device_hash = :deviceHash AND l.released_at IS NULL
             FOR UPDATE
          """,
      nativeQuery = true)
  Optional<ExamDeviceLockEntity> lockOpen(@Param("deviceHash") String deviceHash);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_device_lock SET expires_at = :expiresAt WHERE id = :id
          """,
      nativeQuery = true)
  int expireAt(@Param("id") Long id, @Param("expiresAt") Instant expiresAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_device_lock SET released_at = :now WHERE id = :id
          """,
      nativeQuery = true)
  int release(@Param("id") Long id, @Param("now") Instant now);

  @Query(
      value =
          """
          SELECT a.round_id AS "roundId", a.deadline_at AS "deadlineAt" FROM exam_attempt_binding b
            JOIN exam_attempt a ON a.id = b.attempt_id
           WHERE b.device_hash = :deviceHash AND a.state = 'RUNNING'
             AND (a.student_id = CAST(:studentId AS bigint) OR a.guest_id = CAST(:guestId AS bigint))
          """,
      nativeQuery = true)
  List<HeldPaperRow> runningOn(
      @Param("deviceHash") String deviceHash,
      @Param("studentId") Long studentId,
      @Param("guestId") Long guestId);

  interface HeldPaperRow {
    Long getRoundId();

    Instant getDeadlineAt();
  }
}
