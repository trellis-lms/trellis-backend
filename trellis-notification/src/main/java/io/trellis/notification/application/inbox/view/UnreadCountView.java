package io.trellis.notification.application.inbox.view;

import jakarta.validation.constraints.NotNull;

/**
 * @param count unread items, never more than the counting limit
 * @param hasMore true when there are more unread items than {@code count}
 */
public record UnreadCountView(@NotNull int count, @NotNull boolean hasMore) {}
