package io.trellis.notification.infrastructure.persistence.inbox;

import java.util.Collection;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Native SQL over the rows an account erasure touches (ADR 0004). */
public interface InboxErasureRepository extends Repository<InboxItemEntity, Long> {

  @Query(
      nativeQuery = true,
      value =
          """
          SELECT EXISTS (SELECT 1 FROM notification
                          WHERE author_id = :userId OR published_by = :userId)
          """)
  boolean wroteNotifications(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(nativeQuery = true, value = "DELETE FROM inbox_item WHERE recipient_id = :userId")
  void deleteOwn(long userId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE inbox_item SET subject = :subject
           WHERE kind = :kind AND dedupe_key IN (:dedupeKeys) AND subject <> :subject
          """)
  void renameByKeys(String kind, Collection<String> dedupeKeys, String subject);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      nativeQuery = true,
      value =
          """
          UPDATE inbox_item SET subject = :subject
           WHERE kind = :kind AND target_type = :targetType AND target_id IN (:targetIds)
             AND subject <> :subject
          """)
  void renameByTargets(String kind, String targetType, Collection<Long> targetIds, String subject);
}
