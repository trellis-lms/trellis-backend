package io.trellis.notification.application.mapper;

import io.trellis.notification.application.view.NotificationStatsView;

public final class NotificationStatsMapper {
  private NotificationStatsMapper() {}

  public static NotificationStatsView toNotificationStatsView(final String notificationCode) {
    return new NotificationStatsView(notificationCode, 0, null, null);
  }
}
