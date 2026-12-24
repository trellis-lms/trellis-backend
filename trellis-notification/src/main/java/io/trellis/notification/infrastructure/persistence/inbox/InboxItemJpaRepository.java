package io.trellis.notification.infrastructure.persistence.inbox;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Native SQL over {@code inbox_item} (ADR 0004). The list is a keyset page and lives elsewhere. */
public interface InboxItemJpaRepository extends JpaRepository<InboxItemEntity, Long> {

  /**
   * One statement for every recipient. Returns only those who got a new row, so a fact already in
   * someone's inbox is neither duplicated nor announced again.
   */
  @Query(
      value =
          """
          INSERT INTO inbox_item
                 (recipient_id, kind, subject, context, note, target_type, target_id, dedupe_key,
                  occurred_at, created_at)
          SELECT recipient.id, :kind, :subject, :context, :note, :targetType, :targetId, :dedupeKey,
                 :occurredAt, :createdAt
            FROM unnest(CAST(:recipientIds AS bigint[])) AS recipient(id)
          ON CONFLICT (recipient_id, kind, dedupe_key) DO NOTHING
          RETURNING recipient_id
          """,
      nativeQuery = true)
  List<Long> insertForRecipients(
      @Param("recipientIds") Long[] recipientIds,
      @Param("kind") String kind,
      @Param("subject") String subject,
      @Param("context") String context,
      @Param("note") String note,
      @Param("targetType") String targetType,
      @Param("targetId") Long targetId,
      @Param("dedupeKey") String dedupeKey,
      @Param("occurredAt") Instant occurredAt,
      @Param("createdAt") Instant createdAt);

  @Query(
      value =
          """
          SELECT count(*)
            FROM (SELECT 1 FROM inbox_item i
                   WHERE i.recipient_id = :recipientId AND i.read_at IS NULL
                   LIMIT :atMost) AS unread
          """,
      nativeQuery = true)
  int countUnread(@Param("recipientId") Long recipientId, @Param("atMost") int atMost);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE inbox_item SET read_at = :readAt
           WHERE id = :itemId AND recipient_id = :recipientId AND read_at IS NULL
          """,
      nativeQuery = true)
  int markRead(
      @Param("recipientId") Long recipientId,
      @Param("itemId") Long itemId,
      @Param("readAt") Instant readAt);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE inbox_item SET read_at = :readAt
           WHERE recipient_id = :recipientId AND kind = :kind AND read_at IS NULL
             AND target_type = :targetType AND target_id = :targetId
          """,
      nativeQuery = true)
  int markReadAbout(
      @Param("recipientId") Long recipientId,
      @Param("kind") String kind,
      @Param("targetType") String targetType,
      @Param("targetId") Long targetId,
      @Param("readAt") Instant readAt);

  @Query(
      value =
          """
          SELECT EXISTS (SELECT 1 FROM inbox_item
                          WHERE id = :itemId AND recipient_id = :recipientId)
          """,
      nativeQuery = true)
  boolean existsForRecipient(@Param("recipientId") Long recipientId, @Param("itemId") Long itemId);

  /**
   * Bounded by arrival ({@code created_at}), not by when the fact happened: an item delivered late
   * carries an older time and must still count as unseen.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      value =
          """
          UPDATE inbox_item SET read_at = :readAt
           WHERE recipient_id = :recipientId AND read_at IS NULL AND created_at <= :until
          """,
      nativeQuery = true)
  int markReadUntil(
      @Param("recipientId") Long recipientId,
      @Param("until") Instant until,
      @Param("readAt") Instant readAt);

  /**
   * {@code NOTIFY} is held back until commit, so it goes in the writing transaction. The count only
   * gives the statement a mappable result.
   */
  @Query(
      value =
          """
          SELECT count(pg_notify(:channel, CAST(recipient.id AS text)))
            FROM unnest(CAST(:recipientIds AS bigint[])) AS recipient(id)
          """,
      nativeQuery = true)
  long notifyRecipients(
      @Param("channel") String channel, @Param("recipientIds") Long[] recipientIds);
}
