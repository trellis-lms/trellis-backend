package io.trellis.notification.application.mapper;

import io.trellis.notification.application.view.NotificationListItemView;
import io.trellis.notification.application.view.NotificationView;
import io.trellis.notification.domain.model.Notification;

/** Aggregate to views. Kept in one place so REST and GraphQL can never disagree on a field. */
public final class NotificationMapper {
  private NotificationMapper() {}

  public static NotificationView toNotificationView(final Notification n) {
    return new NotificationView(
        n.code().value(),
        n.content().title(),
        n.content().body(),
        n.content().severity(),
        n.content().audience(),
        n.status(),
        n.version(),
        n.createdAt(),
        n.updatedAt(),
        n.publishedAt(),
        n.archivedAt());
  }

  public static NotificationListItemView toNotificationListItemView(final Notification n) {
    return new NotificationListItemView(
        n.code().value(),
        n.content().title(),
        n.content().severity(),
        n.content().audience(),
        n.status(),
        n.createdAt(),
        n.publishedAt());
  }
}
