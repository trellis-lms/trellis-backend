package io.trellis.notification.web.rest.mapper;

import io.trellis.common.page.CursorPage;
import io.trellis.notification.application.view.NotificationSummary;
import io.trellis.notification.web.rest.dto.reading.NotificationPage;

public final class NotificationMapper {
  private NotificationMapper() {}

  public static NotificationPage toNotificationPage(final CursorPage<NotificationSummary> page) {
    return new NotificationPage(page.items(), page.nextCursor(), page.hasNext());
  }
}
