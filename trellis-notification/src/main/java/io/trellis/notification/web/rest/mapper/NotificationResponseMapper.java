package io.trellis.notification.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.notification.application.view.NotificationListItemView;
import io.trellis.notification.application.view.NotificationStatsView;
import io.trellis.notification.web.rest.dto.reading.NotificationPage;
import io.trellis.notification.web.rest.dto.reading.NotificationStatsResponse;

public final class NotificationResponseMapper {
  private NotificationResponseMapper() {}

  public static NotificationPage toNotificationPage(
      final CursorPage<NotificationListItemView> page) {
    return new NotificationPage(page.items(), page.nextCursor(), page.hasNext());
  }

  public static NotificationStatsResponse toNotificationStatsResponse(
      final NotificationStatsView stats) {
    return new NotificationStatsResponse(
        stats.publishCount(), stats.firstPublishedAt(), stats.lastPublishedAt());
  }
}
