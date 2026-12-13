package io.trellis.notification.infrastructure.persistence;

import io.trellis.notification.infrastructure.persistence.entity.NotificationStatsEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/** Native SQL over {@code notification_stats} (ADR 0004). */
public interface NotificationStatsJpaRepository
    extends Repository<NotificationStatsEntity, String> {
  @Query(
      value = "SELECT s.* FROM notification_stats s WHERE s.notification_code IN (:codes)",
      nativeQuery = true)
  List<NotificationStatsEntity> findByCodes(@Param("codes") Collection<String> codes);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Transactional
  @Query(
      value =
          """
          INSERT INTO notification_stats (notification_code, publish_count, first_published_at, last_published_at, updated_at)
          VALUES (:code, 1, :at, :at, now())
          ON CONFLICT (notification_code) DO UPDATE
             SET publish_count = notification_stats.publish_count + 1,
                 first_published_at = LEAST(notification_stats.first_published_at, EXCLUDED.first_published_at),
                 last_published_at = GREATEST(notification_stats.last_published_at, EXCLUDED.last_published_at),
                 updated_at = now()
          """,
      nativeQuery = true)
  int recordPublished(@Param("code") String code, @Param("at") Instant at);

  /**
   * One keyset batch of the rebuild: copy the source-of-truth columns of up to {@code :batch}
   * notifications after {@code :after}, and return the ids processed. Never-published notifications
   * get no row (and lose a stale one). Each batch is its own transaction, as when it ran on
   * autocommit; only ids come back, so the persistence context does not grow.
   */
  @Transactional
  @Query(
      value =
          """
          WITH batch AS (
              SELECT id, code, publish_count, first_published_at, published_at
                FROM notification WHERE id > :after ORDER BY id LIMIT :batch
          ), removed AS (
              DELETE FROM notification_stats s USING batch b
               WHERE s.notification_code = b.code AND b.publish_count = 0
          ), upserted AS (
              INSERT INTO notification_stats (notification_code, publish_count, first_published_at, last_published_at, updated_at)
              SELECT code, publish_count, first_published_at, published_at, now() FROM batch WHERE publish_count > 0
              ON CONFLICT (notification_code) DO UPDATE
                 SET publish_count = EXCLUDED.publish_count,
                     first_published_at = EXCLUDED.first_published_at,
                     last_published_at = EXCLUDED.last_published_at,
                     updated_at = now()
          )
          SELECT id FROM batch ORDER BY id
          """,
      nativeQuery = true)
  List<Long> rebuildBatch(@Param("after") long after, @Param("batch") int batch);
}
