package io.trellis.notification.application.port;

import io.trellis.notification.api.dto.NotificationAudience;
import io.trellis.notification.api.dto.NotificationSeverity;
import io.trellis.notification.api.dto.NotificationStatus;
import java.time.Instant;

/**
 * The client's own narrowing of the list; a null field does not filter. Ranges are inclusive. A
 * publication range matches the latest publication, so a draft never matches it.
 *
 * @param titleContains case-insensitive title search
 */
public record NotificationSearch(
    NotificationAudience audience,
    String titleContains,
    NotificationStatus status,
    NotificationSeverity severity,
    Instant createdFrom,
    Instant createdTo,
    Instant publishedFrom,
    Instant publishedTo) {}
