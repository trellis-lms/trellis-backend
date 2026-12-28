package io.trellis.platform.events.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface ProcessedEventRepository
    extends Repository<ProcessedEventEntity, ProcessedEventKey> {
  @Modifying
  @Query(
      nativeQuery = true,
      value =
          """
            INSERT INTO processed_event (consumer_name, event_id, correlation_id, processed_at)
            VALUES (:consumer, :eventId, :correlationId, :now)
            ON CONFLICT DO NOTHING
            """)
  int claim(String consumer, UUID eventId, String correlationId, Instant now);

  @Transactional
  @Modifying(clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
            DELETE FROM processed_event WHERE (consumer_name, event_id) IN (
                SELECT consumer_name, event_id FROM processed_event WHERE processed_at < :before LIMIT :batch)
            """)
  int purgeProcessed(Instant before, int batch);
}
