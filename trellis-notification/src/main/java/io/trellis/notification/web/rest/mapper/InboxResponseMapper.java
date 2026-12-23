package io.trellis.notification.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.notification.application.inbox.view.InboxItemView;
import io.trellis.notification.application.inbox.view.UnreadCountView;
import io.trellis.notification.web.rest.dto.inbox.InboxChangedSignal;
import io.trellis.notification.web.rest.dto.inbox.InboxItemResponse;
import io.trellis.notification.web.rest.dto.inbox.InboxPage;
import java.time.Instant;

public final class InboxResponseMapper {
  private InboxResponseMapper() {}

  public static InboxPage toInboxPage(
      final CursorPage<InboxItemView> page, final Instant loadedAt) {
    return new InboxPage(
        page.items().stream().map(InboxResponseMapper::toInboxItemResponse).toList(),
        page.nextCursor(),
        page.hasNext(),
        loadedAt);
  }

  public static InboxItemResponse toInboxItemResponse(final InboxItemView item) {
    return new InboxItemResponse(
        String.valueOf(item.id()),
        item.kind(),
        item.subject(),
        item.context(),
        item.note(),
        item.targetType(),
        String.valueOf(item.targetId()),
        item.occurredAt(),
        item.readAt());
  }

  public static InboxChangedSignal toInboxChangedSignal(final UnreadCountView unread) {
    return new InboxChangedSignal(unread.count(), unread.hasMore());
  }
}
