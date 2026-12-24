package io.trellis.notification.application.support;

import io.trellis.common.validation.FilterValues;
import io.trellis.notification.api.dto.NotificationAudience;
import io.trellis.notification.api.dto.NotificationListParams;
import io.trellis.notification.api.dto.NotificationSeverity;
import io.trellis.notification.api.dto.NotificationStatus;
import io.trellis.notification.application.port.NotificationSearch;
import io.trellis.notification.application.usecase.reading.ListNotificationsQuery;
import java.time.Instant;

/** Turns the text of a list request into a search, or one 400 naming every bad parameter. */
final class NotificationSearches {
  private NotificationSearches() {}

  static NotificationSearch of(final ListNotificationsQuery query) {
    final FilterValues values = new FilterValues();
    final NotificationAudience audience =
        values.oneOf(NotificationListParams.AUDIENCE, query.audience(), NotificationAudience.class);
    final String title = values.text(NotificationListParams.SEARCH, query.titleContains());
    final NotificationStatus status =
        values.oneOf(NotificationListParams.STATUS, query.status(), NotificationStatus.class);
    final NotificationSeverity severity =
        values.oneOf(NotificationListParams.SEVERITY, query.severity(), NotificationSeverity.class);

    final Instant createdFrom =
        values.instant(NotificationListParams.CREATED_FROM, query.createdFrom());
    final Instant createdTo = values.instant(NotificationListParams.CREATED_TO, query.createdTo());
    values.range(
        NotificationListParams.CREATED_FROM,
        createdFrom,
        NotificationListParams.CREATED_TO,
        createdTo);

    final Instant publishedFrom =
        values.instant(NotificationListParams.PUBLISHED_FROM, query.publishedFrom());
    final Instant publishedTo =
        values.instant(NotificationListParams.PUBLISHED_TO, query.publishedTo());
    values.range(
        NotificationListParams.PUBLISHED_FROM,
        publishedFrom,
        NotificationListParams.PUBLISHED_TO,
        publishedTo);
    values.throwIfAny();

    return new NotificationSearch(
        audience, title, status, severity, createdFrom, createdTo, publishedFrom, publishedTo);
  }
}
