package io.trellis.notification.application.port;

import io.trellis.notification.api.dto.NotificationAudience;
import io.trellis.notification.api.dto.NotificationStatus;
import java.util.Set;

/**
 * What a list may return. Visibility is part of the query, not a filter after it, so pages are full
 * and the cursor never skips rows: {@code (status IN visibleStatuses AND audience IN
 * visibleAudiences) OR author = ownerId}, then narrowed by the client's own {@code search}.
 *
 * @param unrestricted managers see everything; the visibility sets are ignored
 * @param ownerId the caller's own notifications are always visible to them; null for non-user
 *     actors
 */
public record NotificationFilter(
    boolean unrestricted,
    Set<NotificationStatus> visibleStatuses,
    Set<NotificationAudience> visibleAudiences,
    Long ownerId,
    NotificationSearch search) {
  public NotificationFilter {
    visibleStatuses = Set.copyOf(visibleStatuses);
    visibleAudiences = Set.copyOf(visibleAudiences);
  }
}
