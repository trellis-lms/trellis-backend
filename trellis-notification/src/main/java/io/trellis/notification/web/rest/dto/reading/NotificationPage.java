package io.trellis.notification.web.rest.dto.reading;

import io.trellis.notification.application.view.NotificationListItemView;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One keyset page of notifications. Same shape as the GraphQL {@code NotificationPage}: pass {@code
 * nextCursor} as {@code after} to get the next page; it is null exactly when {@code hasNext} is
 * false.
 */
public record NotificationPage(
    @NotNull List<NotificationListItemView> items, String nextCursor, @NotNull boolean hasNext) {}
