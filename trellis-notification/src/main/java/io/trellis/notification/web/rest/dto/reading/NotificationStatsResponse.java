package io.trellis.notification.web.rest.dto.reading;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Publication statistics of one notification. Eventually consistent: it is fed by {@code
 * notification.published}, so a publication can show up shortly after it happened.
 *
 * @param publishCount 0 for a notification never published
 * @param firstPublishedAt null while {@code publishCount} is 0
 * @param lastPublishedAt null while {@code publishCount} is 0
 */
public record NotificationStatsResponse(
    @NotNull int publishCount, Instant firstPublishedAt, Instant lastPublishedAt) {}
