package io.trellis.notification.application.usecase.reading;

import io.trellis.common.page.PageSize;

/**
 * One list request. The filters are the text the client sent; null or blank means not filtered.
 *
 * @param first page size, clamped to {@link #MAX_FIRST}
 * @param after cursor of the previous page, or null for the first page
 * @param audience only this audience among those the caller may see
 * @param titleContains case-insensitive title search
 */
public record ListNotificationsQuery(
    int first,
    String after,
    String audience,
    String titleContains,
    String status,
    String severity,
    String createdFrom,
    String createdTo,
    String publishedFrom,
    String publishedTo) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = PageSize.MAX;

  public ListNotificationsQuery {
    first = first <= 0 ? DEFAULT_FIRST : Math.min(first, MAX_FIRST);
    after = after == null || after.isBlank() ? null : after;
  }
}
