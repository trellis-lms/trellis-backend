package io.trellis.platform.events.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface OutboxEventRepository extends Repository<OutboxEventEntity, Long> {
  OutboxEventEntity save(OutboxEventEntity row);

  interface StatusCount {
    String getStatus();

    long getN();
  }

  @Query(nativeQuery = true, value = "SELECT pg_try_advisory_xact_lock(:lockId)")
  boolean lockShard(long lockId);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT o.* FROM outbox_event o
             WHERE o.shard = :shard AND o.status = 'NEW' AND o.next_attempt_at <= :now
               AND NOT EXISTS (SELECT 1 FROM outbox_event p
                                WHERE p.partition_key = o.partition_key AND p.id < o.id
                                  AND p.status IN ('NEW', 'FAILED'))
             ORDER BY o.id
             LIMIT :batch FOR UPDATE OF o SKIP LOCKED
            """)
  List<OutboxEventEntity> dueHeads(int shard, Instant now, int batch);

  @Modifying(clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          "UPDATE outbox_event SET status = 'PUBLISHED', published_at = :now WHERE id IN (:ids)")
  void markPublished(List<Long> ids, Instant now);

  @Modifying(clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
            UPDATE outbox_event
               SET attempts = attempts + 1, last_error = :error, next_attempt_at = :next,
                   status = CASE WHEN attempts + 1 >= :maxAttempts THEN 'FAILED' ELSE 'NEW' END
             WHERE id = :id
            """)
  void recordRejected(long id, String error, Instant next, int maxAttempts);

  @Modifying(clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          "UPDATE outbox_event SET last_error = :error, next_attempt_at = :next WHERE id IN (:ids)")
  void defer(List<Long> ids, String error, Instant next);

  @Query(
      nativeQuery = true,
      value =
          """
            SELECT COALESCE(EXTRACT(EPOCH FROM (:now - MIN(created_at))), 0)::bigint
              FROM outbox_event WHERE status = 'NEW'
            """)
  long oldestNewAge(Instant now);

  @Query(
      nativeQuery = true,
      value = "SELECT status, count(*) AS n FROM outbox_event GROUP BY status")
  List<StatusCount> countByStatus();

  @Transactional
  @Modifying(clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
            DELETE FROM outbox_event WHERE id IN (
                SELECT id FROM outbox_event WHERE status = 'PUBLISHED' AND created_at < :before LIMIT :batch)
            """)
  int purgePublished(Instant before, int batch);
}
