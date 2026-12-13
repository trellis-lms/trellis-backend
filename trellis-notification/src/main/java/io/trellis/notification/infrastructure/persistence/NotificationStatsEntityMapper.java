package io.trellis.notification.infrastructure.persistence;

import io.trellis.notification.application.view.NotificationStatsView;

final class NotificationStatsEntityMapper {
  private NotificationStatsEntityMapper() {}

  static NotificationStatsView toNotificationStatsView(final NotificationStatsEntity row) {
    return new NotificationStatsView(
        row.getNotificationCode(),
        row.getPublishCount(),
        row.getFirstPublishedAt(),
        row.getLastPublishedAt());
  }
}
