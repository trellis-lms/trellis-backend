package io.trellis.notification.api;

import io.trellis.notification.api.dto.InboxItemKind;
import io.trellis.notification.api.dto.InboxTargetType;

/** What another module may do to inbox items that already exist. Call it in your transaction. */
public interface InboxItems {
  /**
   * Marks the person's unread items about one target as read, when the work they point at is done.
   * An item not delivered yet is not affected.
   */
  void markRead(Long ownerId, InboxItemKind kind, InboxTargetType targetType, Long targetId);
}
