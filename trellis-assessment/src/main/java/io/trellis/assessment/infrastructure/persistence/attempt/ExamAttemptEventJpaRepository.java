package io.trellis.assessment.infrastructure.persistence.attempt;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code exam_attempt_event} (ADR 0004). */
public interface ExamAttemptEventJpaRepository extends JpaRepository<ExamAttemptEventEntity, Long> {
  @Query(
      value =
          """
          SELECT e.kind AS "kind", e.left_at AS "leftAt", e.returned_at AS "returnedAt",
                 host(e.client_address) AS "address", e.user_agent AS "userAgent",
                 e.created_at AS "createdAt"
            FROM exam_attempt_event e
           WHERE e.attempt_id = :attemptId
           ORDER BY e.id
          """,
      nativeQuery = true)
  List<EventRow> ofAttempt(@Param("attemptId") Long attemptId);

  interface EventRow {
    String getKind();

    Instant getLeftAt();

    Instant getReturnedAt();

    String getAddress();

    String getUserAgent();

    Instant getCreatedAt();
  }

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

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE exam_attempt_event
             SET client_address = NULL, user_agent = NULL
           WHERE id IN (
             SELECT e.id FROM exam_attempt_event e
               JOIN exam_attempt a ON a.id = e.attempt_id
               JOIN exam_round r ON r.id = a.round_id
              WHERE (e.client_address IS NOT NULL OR e.user_agent IS NOT NULL)
                AND ((r.state IN ('CLOSED', 'ARCHIVED') AND r.closed_at < :cutoff)
                  OR (r.state = 'CANCELLED' AND r.updated_at < :cutoff)
                  OR (r.state IN ('SCHEDULED', 'OPEN') AND r.closes_at < :cutoff))
              LIMIT :limit
                FOR UPDATE OF e SKIP LOCKED)
          """,
      nativeQuery = true)
  int clearAddresses(@Param("cutoff") Instant cutoff, @Param("limit") int limit);
}
