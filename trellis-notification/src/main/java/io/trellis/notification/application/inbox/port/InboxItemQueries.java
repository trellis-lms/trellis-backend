package io.trellis.notification.application.inbox.port;

import io.trellis.common.page.CursorPage;
import io.trellis.notification.application.inbox.view.InboxItemView;

/** Reads of the {@code inbox_item} table. */
public interface InboxItemQueries {
  /** One keyset page, newest first. */
  CursorPage<InboxItemView> page(InboxFilter filter, String after, int limit);

  /** Unread items of one person, counting no further than {@code atMost}. */
  int countUnread(Long recipientId, int atMost);
}
