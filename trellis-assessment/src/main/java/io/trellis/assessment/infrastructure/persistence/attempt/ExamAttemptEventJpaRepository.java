package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_attempt_event} (ADR 0004). */
public interface ExamAttemptEventJpaRepository extends JpaRepository<ExamAttemptEventEntity, Long> {
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          INSERT INTO exam_attempt_event
                 (attempt_id, kind, client_event_id, left_at, returned_at, client_address,
                  user_agent, created_at)
          VALUES (:attemptId, :kind, CAST(:clientEventId AS varchar),
                  CAST(:leftAt AS timestamptz), CAST(:returnedAt AS timestamptz),
                  CAST(CAST(:clientAddress AS varchar) AS inet), CAST(:userAgent AS varchar), :now)
          ON CONFLICT (attempt_id, client_event_id) WHERE client_event_id IS NOT NULL
          DO NOTHING
          """,
      nativeQuery = true)
  int insert(
      @Param("attemptId") Long attemptId,
      @Param("kind") String kind,
      @Param("clientEventId") String clientEventId,
      @Param("leftAt") Instant leftAt,
      @Param("returnedAt") Instant returnedAt,
      @Param("clientAddress") String clientAddress,
      @Param("userAgent") String userAgent,
      @Param("now") Instant now);
}
