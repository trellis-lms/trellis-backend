package io.trellis.notification.application.inbox.usecase.reading;

import io.trellis.common.page.PageSize;
import io.trellis.notification.api.dto.InboxItemKind;

/**
 * @param first page size, clamped to {@link PageSize#MAX}
 * @param after cursor of the previous page, or null for the first page
 * @param unread only unread or only read items, or null for both
 * @param kind only this kind, or null for every kind
 */
public record ListInboxItemsQuery(int first, String after, Boolean unread, InboxItemKind kind) {
  public static final int DEFAULT_FIRST = 20;

  public ListInboxItemsQuery {
    first = first <= 0 ? DEFAULT_FIRST : Math.min(first, PageSize.MAX);
    after = after == null || after.isBlank() ? null : after;
  }
}
