package io.trellis.notification.application.inbox.port;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;
import io.trellis.notification.domain.inbox.model.InboxDelivery;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

/** Writes of the {@code inbox_item} table. */
public interface InboxItemRepository {
  /**
   * Adds the item for every recipient who does not have this fact yet.
   *
   * @return the recipients who got a new item
   */
  List<Long> deliver(InboxDelivery delivery, Instant createdAt);

  /**
   * @return false when nothing changed: no such unread item in this person's inbox
   */
  boolean markRead(Long recipientId, Long itemId, Instant readAt);

  /**
   * @return how many unread items about the target changed
   */
  int markReadAbout(
      Long recipientId,
      InboxItemKind kind,
      InboxTargetType targetType,
      Long targetId,
      Instant readAt);

  boolean exists(Long recipientId, Long itemId);

  void renameByKeys(InboxItemKind kind, Collection<String> dedupeKeys, String subject);

  void renameByTargets(
      InboxItemKind kind, InboxTargetType targetType, Collection<Long> targetIds, String subject);

  /**
   * Marks this person's unread items that had arrived by {@code until}.
   *
   * @return how many changed
   */
  int markReadUntil(Long recipientId, Instant until, Instant readAt);
}
