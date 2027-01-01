package io.trellis.platform.erasure.persistence;

import io.trellis.platform.events.persistence.OutboxEventEntity;
import java.util.Collection;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the platform tables an account erasure touches (ADR 0004). */
public interface PlatformErasureRepository extends Repository<OutboxEventEntity, Long> {

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM outbox_event
           WHERE payload->>'learnerId' = CAST(:userId AS text)
              OR payload->>'principalId' = CAST(:userId AS text)
              OR payload->'recipientIds' = jsonb_build_array(CAST(:userId AS text))
          """)
  void deleteEventsAbout(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(nativeQuery = true, value = "DELETE FROM outbox_event WHERE payload->>:field IN (:values)")
  void deleteEvents(String field, Collection<String> values);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          "DELETE FROM outbox_event WHERE payload->>'kind' = :kind AND payload->>:field IN (:values)")
  void deleteNoticeEvents(String kind, String field, Collection<String> values);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          "DELETE FROM outbox_event WHERE event_type = :eventType AND payload->>:field IN (:values)")
  void deleteEventsOfType(String eventType, String field, Collection<String> values);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM idempotency_record
           WHERE starts_with(idem_key, CAST(:userId AS text) || '/')
              OR starts_with(idem_key, CAST(:userId AS text) || ':')
          """)
  void deleteStoredRepliesOf(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value = "DELETE FROM idempotency_record WHERE strpos(lower(response), lower(:marker)) > 0")
  void deleteStoredRepliesNaming(String marker);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          DELETE FROM media_ref
           WHERE owner_module = :ownerModule
             AND owner_type = :ownerType
             AND owner_id IN (:ownerIds)
          """)
  void deletePictureReferences(String ownerModule, String ownerType, Collection<Long> ownerIds);

  @Query(nativeQuery = true, value = "SELECT EXISTS (SELECT 1 FROM media WHERE owner_id = :userId)")
  boolean ownsPictures(long userId);
}
